"""Build an immutable release plan from main, tagged metadata and successful CI runs."""
import hashlib
import io
import json
from pathlib import Path
import re
import subprocess
import tomllib
from urllib.parse import quote
import zipfile

from api import require

PROJECT = 'AhnrHmLv'  # toukencraft
LOADERS = ('fabric', 'neoforge')
MC = r'\d+\.\d+(?:\.\d+)?'
MOD = r'(?:0|[1-9]\d*)(?:\.(?:0|[1-9]\d*)){2}'
TAG = re.compile(fr'({MOD})\+({MC})')


def numbers(value):
    return tuple(map(int, value.split('.')))


def git(*args):
    return subprocess.check_output(['git', *args]).decode().strip()


def select(version, targets, loader, tags):
    require(re.fullmatch(MOD + r'(?:-(?:alpha|beta)(?:\.\d+)?)?', version), 'Invalid MOD version')
    require(loader in ('both', *LOADERS), 'Choose Both, Fabric or NeoForge')
    available = {tag.split('+', 1)[1] for tag in tags if tag.startswith(version + '+')
                 and re.fullmatch(MC, tag.split('+', 1)[1])}
    chosen = [part.strip() for part in targets.split(',')] if targets.strip() else list(available)
    require(chosen and len(set(chosen)) == len(chosen), 'No matching tags or duplicate targets')
    require(set(chosen) <= available, f'Missing tags for {set(chosen) - available}')
    return sorted(chosen, key=numbers, reverse=True), LOADERS if loader == 'both' else (loader,)


def validate_jar(data, loader, version):
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        if loader == 'fabric':
            meta = json.loads(archive.read('fabric.mod.json'))
            identity = meta['id']
        else:
            meta, = tomllib.loads(archive.read('META-INF/neoforge.mods.toml').decode())['mods']
            identity = meta['modId']
        require(identity == 'toukencraft' and meta['version'] == version, 'Invalid JAR metadata')


def make_plan(api, version, targets, loader):
    selected, loaders = select(version, targets, loader, git('tag', '--list').splitlines())
    source = Path('changelogs', version + '.md')
    require(source.is_file(), f'Missing release notes: {source}')
    notes = source.read_text(encoding='utf-8-sig').strip()
    require(notes, 'Empty release notes')
    known = {mc['version'] for mc in api.request(api.mr + '/tag/game_version')}
    channel = version.split('-')[1].split('.')[0] if '-' in version else 'release'
    projects = {}
    plan = []
    for mc in selected:
        tag = version + '+' + mc
        sha = git('rev-parse', '--verify', 'refs/tags/' + tag + '^{commit}')
        config = json.loads(git('show', sha + ':.github/release.json'))
        props = dict(re.findall(r'(?m)^(\w+)=(.*)$', git('show', sha + ':gradle.properties')))
        require(props['version'].strip() == version and props['minecraft_version'].strip() == mc,
                f'{tag} does not match gradle.properties')
        names = {key: f'toukencraft-{tag}-{key}.jar' for key in LOADERS}
        run, files = api.artifact(sha, names.values())
        jars = []
        table = ['| Loader | Minecraft | Dependencies |', '|---|---|---|']
        link = f'https://github.com/{api.repo}'
        for key in loaders:
            spec = config[key]
            games = spec['game_versions']
            deps = spec['dependencies']
            require(isinstance(games, list) and mc in games and len(set(games)) == len(games)
                    and set(games) <= known, f'{tag}/{key}: invalid Minecraft versions {games}')
            require(isinstance(deps, list) and len(set(deps)) == len(deps), 'Invalid dependencies')
            for dep in deps:
                require(re.fullmatch(r'[\w-]+', dep), 'Invalid dependency slug')
                if dep not in projects:
                    projects[dep] = api.request(api.mr + '/project/' + dep)['id']
            table.append(f"| {key} | {', '.join(games)} | {', '.join(deps) or '—'} |")
            data = files[names[key]]
            validate_jar(data, key, version)
            number = f'{tag}-{key}'
            metadata = {
                'project_id': PROJECT, 'name': number, 'version_number': number,
                'version_type': channel, 'loaders': [key], 'game_versions': games,
                'featured': False,
                'dependencies': [{'project_id': projects[dep], 'dependency_type': 'required'} for dep in deps],
                'changelog': f'{notes}\n\n---\n[GitHub Release]({link}/releases/tag/{quote(tag)})'
                             f' · [Source code]({link}/tree/{sha})',
            }
            jars.append(dict(name=names[key], metadata=metadata, bytes=data,
                             sha256=hashlib.sha256(data).hexdigest(), sha512=hashlib.sha512(data).hexdigest()))
        plan.append(dict(tag=tag, sha=sha, run=run, jars=jars, prerelease=channel != 'release',
                         body='\n'.join(table) + '\n\n' + notes))
    return plan


def digest(plan):
    # Bind approvals to CI runs, SHA, metadata, file names and both content hashes.
    encoded = json.dumps(plan, sort_keys=True, default=lambda data: hashlib.sha256(data).hexdigest())
    return hashlib.sha256(encoded.encode()).hexdigest()
