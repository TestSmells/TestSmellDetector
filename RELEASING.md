# Releasing TestSmellDetector

Releases are built and published automatically by
[`.github/workflows/release.yml`](.github/workflows/release.yml) when a version tag is pushed.

## Version numbers

Versions follow [semantic versioning](https://semver.org): `MAJOR.MINOR.PATCH`, tagged with a `v`
prefix (`v3.0.0`).

- **MAJOR**: existing usage breaks (a command-line option is removed or renamed, the output format
  changes), or detection results change in a way that makes numbers from earlier versions not
  directly comparable, for example a rule fix that changes what a smell reports. Researchers cite
  tool versions, so make these changes visible.
- **MINOR**: new capability that leaves existing usage and results unchanged, such as a new option.
- **PATCH**: fixes that don't change results or usage (crashes, error messages, documentation).

A suffix marks a pre-release, such as `v3.0.0-rc.1`; it is published as a GitHub pre-release.

Between releases, `pom.xml` holds the next planned version with `-SNAPSHOT` (for example
`3.0.0-SNAPSHOT`). The release workflow takes the version from the tag, so the pom does not need to
be edited to release. After a release, bump the snapshot to the next planned version.

## Publishing a release

1. Make sure `master` is green in CI and contains everything for the release.
2. Tag the commit and push the tag:

   ```
   git checkout master
   git pull
   git tag v3.0.0
   git push origin v3.0.0
   ```

   Alternatively, create the release on GitHub (Releases > Draft a new release) with a new tag;
   that triggers the same workflow, which attaches the files to it.
3. The workflow builds the jar with that version, runs the tests, and publishes a release with:
   - `TestSmellDetector-<version>.jar`, the command-line tool;
   - `TestSmellDetector.jar`, the same file under a stable name;
   - `SHA256SUMS.txt`, checksums for both;
   - release notes generated from the pull requests merged since the previous release.
4. Review the generated notes on the release page and highlight any changes to detection results.

The stable file name means this link always downloads the newest release:
<https://github.com/TestSmells/TestSmellDetector/releases/latest/download/TestSmellDetector.jar>

`java -jar TestSmellDetector.jar --version` prints the version of a downloaded jar.

## How the workflow is protected

The workflow has two jobs. **Build** compiles, tests and packages the release files with read-only
access. **Publish** has permission to create releases, runs only for pushed tags, and doesn't check out
or run any code: it only uploads the files Build produced. Pull requests that change the release
process run Build and a read-only check of the files, never Publish.

Tags are checked against the strict [semantic versioning](https://semver.org) pattern by
[`.github/scripts/release-version.sh`](.github/scripts/release-version.sh), which also tests itself
on every run (`release-version.sh --self-test`). Tags such as `v3.0`, `v01.2.3` or `v1.2.3-rc..1`
are rejected before anything is built.

## If something goes wrong

- **The workflow failed before publishing:** fix the problem on `master`, then move the tag to the
  fixed commit: `git tag -f v3.0.0 && git push -f origin v3.0.0`. Only do this if the release was
  never published.
- **A published release is broken:** don't reuse its version. Publish a new patch version
  (`v3.0.1`), and mark the broken release as such in its notes.
