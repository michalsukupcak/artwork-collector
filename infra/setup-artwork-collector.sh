#!/usr/bin/env bash
# Sets up the Firebase project of Artwork Collector. The owner runs it in Google Cloud Shell:
#   bash setup-artwork-collector.sh <project-id>
# Safe to run again: it skips what exists, deletes nothing, and stops if the bucket is in the wrong region.
set -euo pipefail

PROJECT_ID="${1:?Add the project ID, for example: bash setup-artwork-collector.sh artwork-collector}"
REPO_ID="1506393913" # github.com/michalsukupcak/artwork-collector; a number can't be taken over after a rename
REGION="europe-west3"
BUCKET="$PROJECT_ID.firebasestorage.app"
DEPLOYER="github-deploy@$PROJECT_ID.iam.gserviceaccount.com"
export CLOUDSDK_CORE_PROJECT="$PROJECT_ID" CLOUDSDK_CORE_DISABLE_PROMPTS=1

step() { printf '\n== %s\n' "$1"; }
stop() { printf '\nStopped: %s\n' "$1" >&2; exit 1; }

# New accounts and services can take a minute to become visible.
retry() {
  local n
  for n in 1 2 3 4 5; do
    "$@" && return 0
    echo "Not ready yet, trying again in 15 seconds ($n of 5)"
    sleep 15
  done
  stop "this kept failing: $*"
}

grant() { # grant ROLE
  retry gcloud projects add-iam-policy-binding "$PROJECT_ID" \
    --member="serviceAccount:$DEPLOYER" --role="$1" --condition=None --format=none
}

api() { # api METHOD URL [JSON]
  curl --silent --show-error --fail-with-body -X "$1" "$2" \
    -H "Authorization: Bearer $(gcloud auth print-access-token)" \
    -H "x-goog-user-project: $PROJECT_ID" -H "Content-Type: application/json" ${3:+--data "$3"}
}

step "Project"
PROJECT_NUMBER="$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')" ||
  stop "the project $PROJECT_ID was not found. Check the ID in the Firebase console."
[[ "$(gcloud billing projects describe "$PROJECT_ID" --format='value(billingEnabled)')" == [Tt]rue ]] ||
  stop "the project is not on the Blaze plan yet. Upgrade it in the Firebase console, then run this again."

step "Services"
gcloud services enable firebase.googleapis.com cloudresourcemanager.googleapis.com \
  serviceusage.googleapis.com iam.googleapis.com iamcredentials.googleapis.com sts.googleapis.com \
  firebasehosting.googleapis.com firebasestorage.googleapis.com storage.googleapis.com firebaserules.googleapis.com

step "Storage bucket in Frankfurt"
if ! gcloud storage buckets describe "gs://$BUCKET" --format=none 2>/dev/null; then
  retry api POST "https://firebasestorage.googleapis.com/v1alpha/projects/$PROJECT_ID/defaultBucket" \
    "{\"location\": \"$REGION\"}"
fi
location="$(gcloud storage buckets describe "gs://$BUCKET" --format='value(location)')"
[[ "${location,,}" == "$REGION" ]] || stop "the bucket is in $location, not in $REGION. Tell Claude before going on."
# Deleted or replaced files can be restored for 30 days.
gcloud storage buckets update "gs://$BUCKET" --soft-delete-duration=30d

step "Web address"
if ! api GET "https://firebasehosting.googleapis.com/v1beta1/projects/$PROJECT_ID/sites/$PROJECT_ID" >/dev/null 2>&1; then
  retry api POST "https://firebasehosting.googleapis.com/v1beta1/projects/$PROJECT_ID/sites?siteId=$PROJECT_ID" "{}"
fi

step "Account that GitHub deploys with"
gcloud iam service-accounts describe "$DEPLOYER" --format=none 2>/dev/null ||
  gcloud iam service-accounts create github-deploy --display-name="GitHub Actions deploy"
for role in firebase.viewer serviceusage.serviceUsageConsumer firebasehosting.admin \
  serviceusage.apiKeysViewer firebaserules.admin firebasestorage.viewer; do
  grant "roles/$role"
done
# Files in this one bucket only
retry gcloud storage buckets add-iam-policy-binding "gs://$BUCKET" \
  --member="serviceAccount:$DEPLOYER" --role=roles/storage.objectAdmin --format=none

step "Sign-in from GitHub without a stored key"
gcloud iam workload-identity-pools describe github --location=global --format=none 2>/dev/null ||
  gcloud iam workload-identity-pools create github --location=global --display-name="GitHub Actions"
# Only the main branch of this one repository is accepted.
gcloud iam workload-identity-pools providers describe main-branch \
  --workload-identity-pool=github --location=global --format=none 2>/dev/null ||
  retry gcloud iam workload-identity-pools providers create-oidc main-branch \
    --workload-identity-pool=github --location=global \
    --issuer-uri="https://token.actions.githubusercontent.com" \
    --attribute-mapping="google.subject=assertion.sub,attribute.repository_id=assertion.repository_id" \
    --attribute-condition="assertion.repository_id == '$REPO_ID' && assertion.ref == 'refs/heads/main'"
retry gcloud iam service-accounts add-iam-policy-binding "$DEPLOYER" \
  --role=roles/iam.workloadIdentityUser --format=none \
  --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/attribute.repository_id/$REPO_ID"

printf '\nDone. Send Claude this line:\nproject %s, number %s\n' "$PROJECT_ID" "$PROJECT_NUMBER"
