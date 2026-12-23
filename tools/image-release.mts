import { spawnSync } from 'node:child_process'
import { readFileSync } from 'node:fs'

const versionPattern = /^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-([0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*))?$/

function parse(version: string) {
  const match = versionPattern.exec(version)
  if (!match || version.length > 128 || match[4]?.split('.').some(id => /^0\d+$/.test(id))) {
    throw new Error('Expected a Docker-compatible semantic version without build metadata.')
  }
  return { major: match[1], minor: match[2], patch: match[3], preview: !!match[4] }
}

export function releaseVersion(tag: string, properties: string): string {
  const version = tag.replace(/^v/, '')
  parse(version)
  if (!properties.split(/\r?\n/).includes('version=' + version)) {
    throw new Error('The release tag must match the Gradle version.')
  }
  return version
}

export function aliases(version: string, prerelease: boolean): string[] {
  const { major, minor, preview } = parse(version)
  return preview || prerelease ? [] : [major + '.' + minor, major, 'latest']
}

export function advances(version: string, previous: string): boolean {
  const next = parse(version)
  const current = parse(previous)
  if (current.preview || next.preview) throw new Error('Expected stable versions for moving tags.')
  for (const key of ['major', 'minor', 'patch'] as const) {
    if (next[key] !== current[key]) return BigInt(next[key]) > BigInt(current[key])
  }
  return false
}

function docker(args: string[], allowMissing = false): string {
  const result = spawnSync('docker', args, { encoding: 'utf8' })
  if (result.error) throw result.error
  if (result.status !== 0) {
    if (allowMissing && /manifest unknown|manifest_unknown|: not found\s*$/i.test(result.stderr)) return ''
    throw new Error('Docker ' + args[0] + ' failed: ' + result.stderr.trim())
  }
  return result.stdout.trim()
}

export function publish(repository: string, version: string, prerelease: boolean, run = docker) {
  const local = 'flockweave-release:' + version
  const inspect = (name: string, field: string) => run(['image', 'inspect', '--format', field, name])
  const id = inspect(local, '{{.Id}}')
  const label = '{{index .Config.Labels "org.opencontainers.image.version"}}'
  if (inspect(local, label) !== version) throw new Error('Unexpected image version.')
  for (const tag of [version, ...aliases(version, prerelease)]) {
    const target = repository + ':' + tag
    const pull = ['pull', '--platform', 'linux/amd64', target]
    if (run(pull, true)) {
      if (inspect(target, '{{.Id}}') === id) continue
      if (tag === version) throw new Error('Refusing to overwrite ' + target)
      if (!advances(version, inspect(target, label))) continue
    }
    run(['tag', local, target])
    run(['push', target])
    run(pull)
    if (inspect(target, '{{.Id}}') !== id) throw new Error('Verification failed for ' + target)
    console.log('Verified ' + target)
  }
}

if (import.meta.main) {
  const version = releaseVersion(process.env.RELEASE_TAG ?? '', readFileSync('gradle.properties', 'utf8'))
  const target = process.argv[2]
  if (target === 'version') {
    console.log(version)
  } else if (['docker.io/bbobcik/flockweave', 'ghcr.io/bbobcik/flockweave'].includes(target)) {
    publish(target, version, process.env.PRERELEASE !== 'false')
  } else {
    throw new Error('Expected version or a Flockweave registry target.')
  }
}
