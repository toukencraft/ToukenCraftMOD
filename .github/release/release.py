"""Manual ToukenCraft release. Never execute code from the tags or CI artifacts."""
from concurrent.futures import ThreadPoolExecutor
from html import escape
import os
import sys

from api import API, require
from plan import PROJECT, TAG, digest, make_plan, numbers


def report(text):
    print(text.replace('\n::', '\n ::'))
    if 'GITHUB_STEP_SUMMARY' in os.environ:
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a', encoding='utf-8') as summary:
            summary.write(text + '\n')


def index(items, key, wanted):
    result = {}
    for item in items:
        value = item[key]
        if value in wanted:
            require(value not in result, f'Duplicate {key}: {value}')
            result[value] = item
    return result


def load_state(api, plan):
    releases = list(api.pages('releases'))
    gh = index(releases, 'tag_name', {entry['tag'] for entry in plan})
    versions = api.request(f'{api.mr}/project/{PROJECT}/version')
    mr = index(versions, 'version_number', {j['metadata']['name'] for e in plan for j in e['jars']})
    # Project listings omit drafts. Look up the exact CI file before creating anything.
    for entry in plan:
        for jar in entry['jars']:
            number = jar['metadata']['name']
            if number not in mr:
                version = api.request(f"{api.mr}/version_file/{jar['sha512']}?algorithm=sha512",
                                      allow_missing=True)
                if version is not None:
                    mr[number] = version
    return releases, gh, mr


def normalized(text):
    return (text or '').replace('\r\n', '\n').strip()


def check_github(entry, release):
    if not release:
        return 'create'
    tag = entry['tag']
    require(release['name'] == 'ToukenCraft ' + tag, f'GitHub title mismatch: {tag}')
    require(release['prerelease'] == entry['prerelease'] and
            normalized(release['body']) == normalized(entry['body']), f'GitHub metadata mismatch: {tag}')
    assets = {asset['name']: asset for asset in release['assets']}
    require(set(assets) <= {j['name'] for j in entry['jars']}, f'Unexpected assets: {tag}')
    for jar in entry['jars']:
        asset = assets.get(jar['name'])
        if asset:
            require(asset['state'] == 'uploaded' and asset.get('digest') == 'sha256:' + jar['sha256'],
                    f"GitHub file mismatch: {jar['name']}")
    if len(assets) != len(entry['jars']):
        require(release['draft'], f'Missing published assets: {tag}')
        return 'complete draft'
    return 'resume' if release['draft'] else 'skip'


def check_modrinth(jar, version):
    if not version:
        return 'create'
    expected = jar['metadata']
    number = expected['name']
    draft = version['status'] == 'draft'
    require(draft or version['status'] == 'listed', f"Unexpected status for {number}: {version['status']}")
    for key in ('project_id', 'version_number', 'name', 'version_type', 'loaders'):
        require(version[key] == expected[key], f'Modrinth {key} mismatch: {number}')
    require(normalized(version['changelog']) == normalized(expected['changelog']),
            f'Modrinth changelog mismatch: {number}')

    def dependencies(obj):
        return {(d['project_id'], d['dependency_type'], d.get('version_id')) for d in obj['dependencies']}

    require(dependencies(version) == dependencies(expected), f'Dependency mismatch: {number}')
    if set(version['game_versions']) != set(expected['game_versions']):
        require(not draft, f'Draft Minecraft versions mismatch: {number}')
        report(f"**Preserving published Minecraft versions** {number}: {version['game_versions']}")
    if not version['files'] and draft:
        return 'complete draft'
    require(len(version['files']) == 1, f'Unexpected file count: {number}')
    file = version['files'][0]
    require(file['filename'] == jar['name'] and file['hashes']['sha512'] == jar['sha512'],
            f'Modrinth file mismatch: {number}')
    return 'resume' if draft else 'skip'


def inspect(plan, gh, mr, ready=False, finished=False):
    report('| Target | GitHub | Modrinth | CI |\n|---|---|---|---|')
    for entry in plan:
        tag = entry['tag']
        state = check_github(entry, gh.get(tag))
        for jar in entry['jars']:
            number = jar['metadata']['name']
            status = check_modrinth(jar, mr.get(number))
            report(f"| {number} | {state} | {status} | {entry['run']} |")
            if ready:
                require({state, status} <= {'skip', 'resume'}, f'Incomplete draft: {number}')
            if finished:
                require(state == status == 'skip', f'Publication incomplete: {number}')


def stage_github(api, plan, gh):
    for entry in plan:
        tag = entry['tag']
        release = gh.get(tag)
        if release and not release['draft']:
            continue
        if not release:
            release = api.request(api.gh + '/releases', 'POST', {
                'tag_name': tag, 'name': 'ToukenCraft ' + tag, 'body': entry['body'],
                'draft': True, 'prerelease': entry['prerelease'],
            })
            require(release['draft'], f'Expected GitHub draft: {tag}')
        for jar in entry['jars']:
            if not any(a['name'] == jar['name'] for a in release['assets']):
                api.upload_github(release['id'], jar)


def stage_modrinth(api, plan, mr):
    for entry in plan:
        for jar in entry['jars']:
            existing = mr.get(jar['metadata']['name'])
            if not existing or not existing['files']:
                api.upload_modrinth(jar, existing)


def latest_tag(releases):
    # Compare MOD first; SemVer alone would ignore the Minecraft build metadata.
    tags = [r['tag_name'] for r in releases if not r['draft'] and not r['prerelease']
            and TAG.fullmatch(r['tag_name'])]
    return max(tags, key=lambda tag: tuple(numbers(x) for x in tag.split('+')), default=None)


def publish(api, plan, gh, mr, *, resume_only=False):
    if resume_only:
        report('### Resume only — skipping all uploads')
    else:
        with ThreadPoolExecutor(max_workers=2) as pool:
            github = pool.submit(stage_github, api, plan, gh)
            modrinth = pool.submit(stage_modrinth, api, plan, mr)
            github.result()
            modrinth.result()
        _, gh, mr = load_state(api, plan)
    report('### Staging verification')
    inspect(plan, gh, mr, ready=True)
    api.confirm_tags(plan)
    for tag, release in gh.items():
        if release['draft']:
            api.request(f"{api.gh}/releases/{release['id']}", 'PATCH',
                        {'draft': False, 'make_latest': 'false'})
            report(f'- Published GitHub {tag}')
    releases = list(api.pages('releases'))
    gh = index(releases, 'tag_name', set(gh))
    for entry in plan:
        require(check_github(entry, gh.get(entry['tag'])) == 'skip', 'GitHub publication incomplete')
    latest = latest_tag(releases)
    if latest in gh:
        current = api.request(api.gh + '/releases/latest', allow_missing=True)
        if not current or current['tag_name'] != latest:
            api.request(f"{api.gh}/releases/{gh[latest]['id']}", 'PATCH', {'make_latest': 'true'})
            report(f'- Latest: {latest}')
    for number, version in mr.items():
        if version['status'] == 'draft':
            api.request(f"{api.mr}/version/{version['id']}", 'PATCH', {'status': 'listed'})
            report(f'- Published Modrinth {number}')
    _, gh, mr = load_state(api, plan)
    report('### Final verification')
    inspect(plan, gh, mr, finished=True)
    for entry in plan:
        tag = entry['tag']
        report(f"- [GitHub {tag}]({gh[tag]['html_url']})")
        for jar in entry['jars']:
            number = jar['metadata']['name']
            report(f"  - [Modrinth {number}](https://modrinth.com/mod/toukencraft/version/{mr[number]['id']})")


def main(mode):
    require(mode in ('preview', 'publish'), 'Specify preview or publish')
    require(os.environ['GITHUB_REF'] == 'refs/heads/main', 'Run from main')
    api = API()
    require(api.repo.lower() == 'toukencraft/toukencraftmod', 'Unexpected release repository')
    plan = make_plan(api, os.environ['MOD_VERSION'].strip(), os.getenv('MINECRAFT', ''),
                     os.environ['LOADER'].lower())
    fingerprint = digest(plan)
    report(f"## {mode}: {len(plan)} GitHub releases / {sum(len(e['jars']) for e in plan)} Modrinth versions")
    report(f'Plan SHA-256: `{fingerprint}`')
    if mode == 'publish':
        require(os.getenv('MODRINTH_TOKEN'), 'Missing production MODRINTH_TOKEN')
        require(os.getenv('APPROVED_DIGEST') == fingerprint, 'Plan changed. Start a new preview.')
    elif not os.getenv('MODRINTH_TOKEN'):
        report('Modrinth draft visibility requires MODRINTH_READ_TOKEN. Private drafts rechecked after approval.')
    _, gh, mr = load_state(api, plan)
    inspect(plan, gh, mr)
    if mode == 'preview':
        for entry in plan:
            report(f"\n### {entry['tag']} ({entry['sha']})\n\n{entry['body']}\n")
            for jar in entry['jars']:
                report(f"- {jar['name']} SHA-256: {jar['sha256']}")
        with open(os.environ['GITHUB_OUTPUT'], 'a') as output:
            print('digest=' + fingerprint, file=output)
        return
    api.confirm_tags(plan)
    api.writable = True
    try:
        publish(api, plan, gh, mr, resume_only=os.getenv('RESUME_ONLY') == 'true')
    except Exception:
        report('### Interrupted — current state and actions on retry')
        try:
            _, gh, mr = load_state(api, plan)
            inspect(plan, gh, mr)
        except Exception as error:
            report(f'Could not reconcile all targets: {escape(str(error))}')
        raise


if __name__ == '__main__':
    try:
        main(sys.argv[1])
    except Exception as exc:
        report(f'\n**Stopped**: {escape(str(exc))}')
        raise
