import { test } from 'node:test'
import assert from 'node:assert/strict'
import { advances, aliases, publish, releaseVersion } from './image-release.mts'

test('validates the release before building', () => {
  assert.equal(releaseVersion('v1.2.3', 'version=1.2.3\n'), '1.2.3')
  assert.throws(() => releaseVersion('1.2.4', 'version=1.2.3'))
  for (const invalid of ['01.0.0', '1.2', '1.2.3-01', '1.2.3+build', '1.2.3;exit']) {
    assert.throws(() => releaseVersion(invalid, 'version=' + invalid))
  }
})

test('keeps prereleases off moving tags and compares versions numerically', () => {
  assert.deepEqual(aliases('1.2.3', false), ['1.2', '1', 'latest'])
  assert.deepEqual(aliases('1.2.3', true), [])
  assert.deepEqual(aliases('1.2.3-rc.1', false), [])
  assert.ok(advances('1.10.0', '1.9.9'))
  assert.ok(!advances('1.8.2', '2.0.0'))
})

test('retries missing aliases without replacing exact tags or rolling back latest', () => {
  const versions = new Map([['test:latest', '2.0.0']])
  const pushed: string[] = []
  function simulate(args: string[]) {
    const target = args.at(-1)!
    const version = target.startsWith('flockweave-release:') ? '1.2.3' : versions.get(target)
    if (args[0] === 'push') {
      pushed.push(target)
      versions.set(target, '1.2.3')
    }
    return version ?? ''
  }
  publish('test', '1.2.3', false, simulate)
  versions.delete('test:1')
  publish('test', '1.2.3', false, simulate)
  assert.deepEqual(pushed, ['test:1.2.3', 'test:1.2', 'test:1', 'test:1'])
  versions.set('test:1.2.3', 'conflicting')
  assert.throws(() => publish('test', '1.2.3', false, simulate), /Refusing/)
})
