# Releasing ktoml

## 1. Prepare the release

Run the tests, lint and [API checks](BINARY_COMPATIBILITY.md) before requesting a release.

```sh
./gradlew build -x detekt -PapiStrictKlibValidation=true -Pkotlin.native.enableKlibsCrossCompilation=true
./gradlew detektAll diktatCheck
```

Run [VerCraft](https://github.com/orchestr7/vercraft) from a clean, up-to-date `main` at the
approved commit. Use a full clone with `origin` pointing to this repository.
**`makeRelease` pushes the release branch and tag immediately.** Run it only after release approval.

For the first release after migrating from Reckon, choose an unused major or minor version
ending in `.0`. VerCraft uses release branches to calculate versions, so it cannot infer the
next release line from old tags alone. Replace `1.0.0` below with the approved version.

```sh
./gradlew makeRelease -PsemVer=1.0.0
```

This example creates `release/1.0.x` and `v1.0.0`. Keep the release branch in the repository.
For later releases, run **one** of the following commands from `main`.

```sh
./gradlew makeRelease -PreleaseType=MINOR
./gradlew makeRelease -PreleaseType=MAJOR
```

For a patch, push or merge the approved fix into the existing `release/<major>.<minor>.x`
branch. VerCraft counts commits since the branch split from `main`. For example, one new
commit on `release/1.0.x` gives `1.0.1`. A tag push alone cannot start a release.

Every push to a release branch starts [CI](.github/workflows/release.yml). CI runs the
build, tests and API checks, signs and stages the artifacts on Sonatype, then creates a GitHub release
for the same version and commit. GitHub creates the patch tag if it is missing.

## 2. Publish to Maven Central

After CI succeeds, publish the staged artifacts manually in the Sonatype Central Portal.

1. Sign in to [Sonatype Central Portal → Deployments](https://central.sonatype.com/publishing/deployments)
   with an account that can publish under `com.akuleshov7`.
2. Find `com.akuleshov7 (via OSSRH Staging API)`. Check that the deployment contains
   `com.akuleshov7:ktoml-core` and the other ktoml modules at the version from the GitHub release.
   If the status is already `PUBLISHING` or `PUBLISHED`, skip to step 5.
3. For `PENDING` or `VALIDATING`, wait and click **Refresh**. If the status is `FAILED`,
   review **Validation Results** on the deployment card and resolve the reported errors.
4. When the status is `VALIDATED`, click **Publish** on the matching deployment.
   Published versions cannot be replaced.
5. While the status is `PUBLISHING`, wait and click **Refresh**. The release is complete
   when the Portal shows **`PUBLISHED`**.

Use the Portal status to confirm publication. A Maven Central directory can return `404`
while individual artifacts are already available.

### If the deployment is missing

Check the **Sign and stage artifacts on Sonatype** step in the release workflow. For example,
the CI log for `0.8.0` included this line.

```text
Created staging repository 'com.akuleshov7--26fe9156-c913-4ebc-9543-d7f695a1b21d' at https://ossrh-staging-api.central.sonatype.com/service/local/repositories/com.akuleshov7--26fe9156-c913-4ebc-9543-d7f695a1b21d/content/
```

CI runs `publishToSonatype`. An [open staging repository](https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/#known-limitations)
must be closed before it appears in the Portal. If the repository for this release is still
open, check out the release branch at the commit built by CI. Set `SONATYPE_USER` and
`SONATYPE_PASSWORD` to the same Portal token credentials used by CI, then run

```sh
./gradlew -Prelease findSonatypeStagingRepository closeSonatypeStagingRepository
```

This submits the existing artifacts for validation. Return to
[Deployments](https://central.sonatype.com/publishing/deployments) and complete the release
with **Publish**.
