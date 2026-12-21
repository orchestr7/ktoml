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

## 2. Manual promotion after CI staging

Look for this line in the CI logs.

```text
Created staging repository 'com.akuleshov7--367d523a-ce26-49b3-91f1-e37efd243dab' at https://ossrh-staging-api.central.sonatype.com/service/local/repositories/com.akuleshov7--367d523a-ce26-49b3-91f1-e37efd243dab/content/
```

**Use the exact same Portal token that CI used to publish.**
For `401`, check that you used a valid [Portal token](https://central.sonatype.org/publish/generate-portal-token/) instead of your account password.

```bash
# YOUR_TOKEN is the Base64-encoded token username:password pair
export TOKEN='CREATE IT FROM LOGIN-PASSWORD'

# Check the staging repositories
curl -H "Authorization: Bearer $TOKEN" \
  "https://ossrh-staging-api.central.sonatype.com/manual/search/repositories?ip=any&profile_id=com.akuleshov7"

# Example response
# {"repositories":[{"key":"nAOjPo/any/com.akuleshov7--367d523a-ce26-49b3-91f1-e37efd243dab","state":"open","description":"com.akuleshov7:ktoml:1.0.0","portal_deployment_id":null}]}
```

Match the `open` repository to the CI log and version. Replace the example key below with
the **full `key`** from your response, including the prefix and slashes.

```bash
# Promote to Maven Central automatically after validation
curl -X POST -H "Authorization: Bearer $TOKEN" \
  "https://ossrh-staging-api.central.sonatype.com/manual/upload/repository/nAOjPo/any/com.akuleshov7--367d523a-ce26-49b3-91f1-e37efd243dab?publishing_type=automatic"
```

Confirm `PUBLISHED` in the [Central Portal](https://central.sonatype.com/publishing/deployments).
