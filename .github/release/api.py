"""Small REST client for the two release services. Python 3.11+, stdlib only."""
import io
import json
import os
import secrets
import time
import zipfile
from hashlib import sha256
from http.client import IncompleteRead
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlencode
from urllib.request import Request, urlopen


def require(condition, message):
    if not condition:
        raise ValueError(message)


def multipart(fields, filename, jar):
    boundary = secrets.token_hex(24)
    body = (
        f'--{boundary}\r\nContent-Disposition: form-data; name="data"\r\n'
        f'Content-Type: application/json\r\n\r\n{json.dumps(fields)}\r\n'
        f'--{boundary}\r\nContent-Disposition: form-data; name="jar"; filename="{filename}"\r\n'
        'Content-Type: application/java-archive\r\n\r\n'
    ).encode() + jar + f'\r\n--{boundary}--\r\n'.encode()
    return body, f'multipart/form-data; boundary={boundary}'


class API:
    def __init__(self, writable=False):
        self.repo = os.environ['GITHUB_REPOSITORY']
        self.gh = 'https://api.github.com/repos/' + self.repo
        self.mr = 'https://api.modrinth.com/v2'
        self.writable = writable

    def request(self, url, method='GET', data=None, content_type='application/json', binary=False, allow_missing=False):
        require(method == 'GET' or self.writable, 'Preview cannot write')
        if data is not None and not isinstance(data, bytes):
            data = json.dumps(data).encode()
        req = Request(url, data=data, method=method, headers={
            'User-Agent': f'{self.repo}/release (https://github.com/{self.repo})',
            'Content-Type': content_type,
        })
        if url.startswith(self.mr + '/'):
            auth = os.getenv('MODRINTH_TOKEN')
        else:
            require(url.startswith((self.gh + '/', 'https://uploads.github.com/repos/' + self.repo + '/')),
                    'Unexpected GitHub endpoint')
            auth = 'Bearer ' + os.environ['GH_TOKEN']
        if auth:
            # GitHub artifact downloads redirect to a signed storage URL.
            req.add_unredirected_header('Authorization', auth)
        for attempt in range(4):
            delay = 2 ** attempt
            try:
                with urlopen(req, timeout=60) as response:
                    body = response.read()
                return body if binary else (json.loads(body) if body else None)
            except HTTPError as exc:
                if allow_missing and exc.code == 404:
                    return None
                if exc.code == 429:
                    after = exc.headers.get('Retry-After', '')
                    if after.isdigit():
                        delay = max(delay, int(after))
                elif method == 'POST' or exc.code not in (408, 500, 502, 503, 504):
                    raise RuntimeError(f'{method} {url}: HTTP {exc.code}: {exc.read(500)!r}') from exc
                if attempt == 3:
                    raise
            except (URLError, TimeoutError, ConnectionError, IncompleteRead):
                # A lost POST response may mean the draft was created. Reconcile on rerun.
                if method == 'POST' or attempt == 3:
                    raise
            time.sleep(delay)

    def pages(self, path, key=None, **params):
        page = 1
        while True:
            query = urlencode(dict(params, per_page=100, page=page))
            result = self.request(f'{self.gh}/{path}?{query}')
            rows = result[key] if key else result
            yield from rows
            if len(rows) < 100:
                return
            page += 1

    def artifact(self, sha, names):
        runs = self.pages('actions/workflows/ci.yml/runs', 'workflow_runs',
                          head_sha=sha, status='success')
        for run in runs:
            if (run['event'] not in ('push', 'workflow_dispatch') or run['head_sha'] != sha
                    or run['conclusion'] != 'success' or run['head_repository']['full_name'] != self.repo):
                continue
            artifacts = [a for a in self.pages(f"actions/runs/{run['id']}/artifacts", 'artifacts')
                         if a['name'] == 'ToukenCraft' and not a['expired']]
            if not artifacts:
                continue
            require(len(artifacts) == 1, f'Ambiguous CI artifacts for {sha}')
            item = artifacts[0]
            blob = self.request(f"{self.gh}/actions/artifacts/{item['id']}/zip", binary=True)
            require(item.get('digest') == 'sha256:' + sha256(blob).hexdigest(), 'Invalid CI archive digest')
            with zipfile.ZipFile(io.BytesIO(blob)) as archive:
                paths = [p for p in archive.namelist() if p.endswith('.jar')]
                require(sorted(p.split('/')[-1] for p in paths) == sorted(names),
                        f'Unexpected CI jars: {paths}')
                return run['id'], {p.split('/')[-1]: archive.read(p) for p in paths}
        raise ValueError(f'No successful CI with unexpired artifacts for {sha}. Rerun CI on this commit.')

    def confirm_tags(self, plan):
        for entry in plan:
            ref = quote(entry['tag'], safe='')
            commit = self.request(f'{self.gh}/commits/{ref}')
            require(commit['sha'] == entry['sha'], f'Tag changed: {ref}')

    def upload_github(self, release_id, jar):
        name = quote(jar['name'], safe='')
        return self.request(f'https://uploads.github.com/repos/{self.repo}/releases/'
                            f'{release_id}/assets?name={name}', 'POST', jar['bytes'], 'application/java-archive')

    def upload_modrinth(self, jar, existing):
        fields = {'file_types': {}} if existing else dict(jar['metadata'], file_parts=['jar'], primary_file='jar', status='draft')
        url = self.mr + '/version' + (f"/{existing['id']}/file" if existing else '')
        return self.request(url, 'POST', *multipart(fields, jar['name'], jar['bytes']))
