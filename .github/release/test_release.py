"""Offline release tests: python -B -m unittest discover -s .github/release"""
from copy import deepcopy
from hashlib import sha256, sha512
import io
from unittest import TestCase
from unittest.mock import patch
import zipfile

from api import API
from plan import PROJECT, digest, select
from release import inspect, latest_tag, load_state, publish


class Services(API):
    """In-memory endpoints, refusing all unexpected requests."""
    def __init__(self):
        self.repo = 'toukencraft/ToukenCraftMOD'
        self.gh, self.mr = 'github', 'modrinth'
        self.github, self.modrinth, self.writes = [], [], []
        self.latest = None
        self.hide_drafts = False
        self.fail = None

    def confirm_tags(self, plan):
        pass

    def pages(self, path, *args, **kwargs):
        assert path == 'releases'
        return deepcopy(self.github)

    def request(self, url, method='GET', data=None, **kwargs):
        if method == 'GET':
            if url == f'modrinth/project/{PROJECT}/version':
                return deepcopy([v for v in self.modrinth if not self.hide_drafts or v['status'] != 'draft'])
            if url.startswith('modrinth/version_file/'):
                assert kwargs.get('allow_missing')
                for version in self.modrinth:
                    for file in version['files']:
                        if url == f"modrinth/version_file/{file['hashes']['sha512']}?algorithm=sha512":
                            return deepcopy(version)
                return None
            if url == 'github/releases/latest':
                return self.latest
            raise AssertionError(url)
        if self.fail == url:
            raise ConnectionError(url)
        self.writes.append(url)
        if url == 'github/releases' and method == 'POST':
            self.github.append(dict(data, id=len(self.github), assets=[], html_url='https://example.org'))
            return deepcopy(self.github[-1])
        assert method == 'PATCH'
        pos = int(url.rsplit('/', 1)[1])
        if url.startswith('github/releases/'):
            self.github[pos].update(data)
            if data.get('make_latest') == 'true':
                self.latest = self.github[pos]
        else:
            assert url.startswith('modrinth/version/')
            assert all(not r['draft'] for r in self.github)
            self.modrinth[pos].update(data)

    def upload_github(self, release_id, jar):
        self.writes.append('asset')
        self.github[release_id]['assets'].append(
            dict(name=jar['name'], state='uploaded', digest='sha256:' + jar['sha256']))

    def upload_modrinth(self, jar, existing):
        self.writes.append('file')
        if not existing:
            self.modrinth.append(dict(jar['metadata'], id=len(self.modrinth), files=[], status='draft'))
        target = self.modrinth[existing['id']] if existing else self.modrinth[-1]
        target['files'].append(dict(filename=jar['name'], hashes={'sha512': jar['sha512']}))

    def execute(self, plan, **kwargs):
        _, gh, mr = load_state(self, plan)
        inspect(plan, gh, mr)
        publish(self, plan, gh, mr, **kwargs)


def fixture():
    tag = '1.3.0+26.4.1'
    jars = []
    for loader in ('fabric', 'neoforge'):
        name = tag + '-' + loader
        meta = dict(project_id=PROJECT, name=name, version_number=name, version_type='release',
                    loaders=[loader], game_versions=['26.4.1'], dependencies=[], changelog='Changes')
        jars.append(dict(metadata=meta, name=name + '.jar', sha256=sha256(name.encode()).hexdigest(),
                         sha512=sha512(name.encode()).hexdigest()))
    return [dict(tag=tag, prerelease=False, body='Changes', jars=jars, run=42)]


class ReleaseTests(TestCase):
    def setUp(self):
        reporter = patch('release.report')
        reporter.start()
        self.addCleanup(reporter.stop)
        self.plan = fixture()
        self.api = Services()

    def test_exact_targets(self):
        tags = ['1.3.0+26.4.1', '1.3.0+1.21.1', '1.3.1+26.3']
        self.assertEqual(select('1.3.0', '', 'both', tags)[0], ['26.4.1', '1.21.1'])
        self.assertEqual(select('1.3.0', '1.21.1', 'fabric', tags), (['1.21.1'], ('fabric',)))
        for targets in ('26.4', '1.21.1,26.3', '1.21.1,1.21.1'):
            with self.assertRaises(ValueError):
                select('1.3.0', targets, 'both', tags)

    def test_ci_archive_digest_and_expiration(self):
        api = API.__new__(API)
        api.gh = api.repo = 'repo'
        run = dict(id=1, event='push', head_repository={'full_name': 'repo'}, head_sha='a', conclusion='success')
        data = io.BytesIO()
        with zipfile.ZipFile(data, 'w') as archive:
            archive.writestr('fabric/build/libs/test.jar', b'jar')
        item = dict(name='ToukenCraft', id=2, expired=False, digest='sha256:' + sha256(data.getvalue()).hexdigest())
        api.pages = lambda path, *a, **kw: [run] if 'workflows' in path else [item]
        api.request = lambda *a, **kw: data.getvalue()
        self.assertEqual(api.artifact('a', ['test.jar']), (1, {'test.jar': b'jar'}))
        item['digest'] = 'bad'
        with self.assertRaisesRegex(ValueError, 'digest'):
            api.artifact('a', ['test.jar'])
        item['expired'] = True
        with self.assertRaisesRegex(ValueError, 'unexpired'):
            api.artifact('a', ['test.jar'])

    def test_recover_hidden_drafts_by_file(self):
        self.api.hide_drafts = True
        self.api.fail = 'github/releases/0'
        with self.assertRaises(ConnectionError):
            self.api.execute(self.plan)
        self.api.fail = None
        self.api.writes.clear()
        self.api.execute(self.plan, resume_only=True)
        self.assertEqual(self.api.writes, ['github/releases/0', 'github/releases/0',
                                           'modrinth/version/0', 'modrinth/version/1'])

    def test_recovery_refuses_missing_or_wrong_draft_before_writing(self):
        self.api.hide_drafts = True
        self.api.fail = 'github/releases/0'
        with self.assertRaises(ConnectionError):
            self.api.execute(self.plan)
        self.api.fail = None
        self.api.writes.clear()
        self.api.modrinth[-1]['project_id'] = 'other'
        with self.assertRaisesRegex(ValueError, 'project_id mismatch'):
            self.api.execute(self.plan, resume_only=True)
        self.api.modrinth.pop()
        with self.assertRaisesRegex(ValueError, 'Incomplete draft'):
            self.api.execute(self.plan, resume_only=True)
        self.assertFalse(self.api.writes)

    def test_resume_after_partial_publication(self):
        self.api.fail = 'modrinth/version/1'
        with self.assertRaises(ConnectionError):
            self.api.execute(self.plan)
        self.assertEqual([v['status'] for v in self.api.modrinth], ['listed', 'draft'])
        self.api.fail = None
        self.api.writes.clear()
        self.api.execute(self.plan)
        self.assertEqual(self.api.writes, ['modrinth/version/1'])

    def test_missing_draft_files_and_repeat(self):
        self.api.fail = 'github/releases/0'
        with self.assertRaises(ConnectionError):
            self.api.execute(self.plan)
        self.api.github[0]['assets'].pop()
        self.api.modrinth[0]['files'].clear()
        self.api.fail = None
        self.api.execute(self.plan)
        self.api.modrinth[0]['game_versions'] = ['26.4.1', '26.4.2']
        self.api.writes.clear()
        self.api.execute(self.plan)
        self.assertFalse(self.api.writes)

    def test_stop_before_writing_on_mismatch(self):
        self.api.execute(self.plan)
        self.api.writes.clear()
        for key in ('sha256', 'sha512'):
            changed = deepcopy(self.plan)
            changed[0]['jars'][1][key] = 'different'
            self.assertNotEqual(digest(changed), digest(self.plan))
            with self.assertRaisesRegex(ValueError, 'file mismatch'):
                self.api.execute(changed)
        self.assertFalse(self.api.writes)

    def test_latest(self):
        items = [dict(tag_name=tag, draft=False, prerelease=False) for tag in
                 ('1.3.0+26.4.1', '1.3.1+1.21.8', '1.3.1+1.21.11')]
        items.append(dict(tag_name='1.4.0+26.5', draft=True, prerelease=False))
        items.append(dict(tag_name='1.5.0-beta.1+27.1', draft=False, prerelease=True))
        self.assertEqual(latest_tag(items), '1.3.1+1.21.11')
