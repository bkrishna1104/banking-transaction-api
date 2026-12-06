# banking-transaction-api

**TechVantageSolutions - Internal Banking Operations Portal - Transaction API** (training project, synthetic data only)

Transaction history and SIMULATED fund transfers (SUCCESS / PENDING / FAILED). Validates accounts via account-api. Never moves money.

| Item | Value |
|---|---|
| Port | 8083 |
| Kubernetes Service (DNS) | `transaction-api` in namespace `banking-dev` |
| Depends on | account-api (http://account-api:8082) |
| Image repository | `<account>.dkr.ecr.<region>.amazonaws.com/banking/transaction-api` |
| Helm chart | `helm/transaction-api` |
| Pipeline | `.github/workflows/ci-cd.yml` (GitHub Actions, 22 steps) and `rollback.yml` (manual Helm rollback) |

## Endpoints

| Endpoint |
|---|
| `GET /api/v1/transactions?accountId=&status=` |
| `GET /api/v1/transactions/{transactionId}` |
| `GET /api/v1/transactions/{transactionId}/status` |
| `POST /api/v1/transfers` |
| `GET /api/v1/info` |

Health probes: `/actuator/health/liveness`, `/actuator/health/readiness`. OpenAPI: `/swagger-ui.html`, `/v3/api-docs`.

## Repository layout

```text
src/main/java/...      application code (config, model, repository, dto, service, client, data, web)
src/test/java/...      JUnit 5 unit + Spring Boot integration tests
pom.xml                Spring Boot 3.5.3 parent, pinned plugin versions
Dockerfile             multi-stage, non-root runtime
helm/transaction-api/            Helm chart (values.yaml + values-dev.yaml)
scripts/smoke-test.sh  post-deployment smoke test (port-forward or --base-url)
.github/workflows/     ci-cd.yml (build, gates, OIDC deploy) + rollback.yml
```

## Local execution

```bash
# Prerequisites: Java 21, Maven 3.9
mvn -B -ntp verify                       # compile + unit/integration tests + JaCoCo report
ACCOUNT_API_BASE_URL=http://localhost:8082 BANKING_DATA_CUSTOMERS=200 mvn -B -ntp spring-boot:run
curl -s -X POST localhost:8083/api/v1/transfers -H "Content-Type: application/json" -d '{"fromAccountId":"ACC000000001","toAccountId":"ACC000000002","amount":250}' | jq
open http://localhost:8083/swagger-ui.html
```

Dataset size: `BANKING_DATA_CUSTOMERS`, `BANKING_DATA_ACCOUNTS`, `BANKING_DATA_TRANSACTIONS`, `BANKING_DATA_SEED` (keep identical across the three backends).

## Docker execution

```bash
DOCKER_BUILDKIT=1 docker build -t transaction-api:local --build-arg APP_VERSION=1.0.0 --build-arg GIT_COMMIT=$(git rev-parse HEAD) .
docker run --rm -p 8083:8083 --read-only --tmpfs /tmp --cap-drop ALL --security-opt no-new-privileges \
  --add-host=host.docker.internal:host-gateway -e ACCOUNT_API_BASE_URL=http://host.docker.internal:8082 transaction-api:local
curl -s localhost:8083/actuator/health/readiness
```

## Kubernetes deployment (manual; normally done by the GitHub Actions workflow)

```bash
export AWS_REGION=ap-south-1
ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
TAG=1.0.0-0-$(git rev-parse --short=7 HEAD)
helm upgrade --install transaction-api helm/transaction-api -n banking-dev \
  -f helm/transaction-api/values.yaml -f helm/transaction-api/values-dev.yaml \
  --set image.repository=$ACCOUNT.dkr.ecr.$AWS_REGION.amazonaws.com/banking/transaction-api --set-string image.tag=$TAG \
  --wait --timeout 6m
kubectl -n banking-dev rollout status deploy/transaction-api
bash scripts/smoke-test.sh --app transaction-api --namespace banking-dev
```

## Notes

- All data is **synthetic**; H2 in-memory data is lost on every Pod restart and each replica has its own copy - unsuitable for production banking.
- Troubleshooting: [TROUBLESHOOTING.md](TROUBLESHOOTING.md). Full project documentation lives in the TECHVANTAGESOLUTIONS-BANKING-DEVSECOPS package (`documentation/`).
