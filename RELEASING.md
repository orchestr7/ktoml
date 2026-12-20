# Releasing ktoml

## 1. Check and tag

Run the tests, lint and [API checks](BINARY_COMPATIBILITY.md) before requesting a release.

```sh
./gradlew build -x detekt -PapiStrictKlibValidation=true -Pkotlin.native.enableKlibsCrossCompilation=true
./gradlew detektAll diktatCheck
```

Once authorized to release, tag the approved commit (replace `v1.0.0` with your version).
Pushing a `v*` tag [starts CI](.github/workflows/release.yml), which stages the artifacts and creates a GitHub release.

```sh
git tag v1.0.0
git push origin v1.0.0
```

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
