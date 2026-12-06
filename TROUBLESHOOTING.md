# banking-transaction-api - Troubleshooting

Quick reference for the most common problems with this component. The full guide, with 22 scenarios including investigation steps, root cause, prevention and interview questions, is `documentation/18-TROUBLESHOOTING-GUIDE.md`.

| Symptom | Investigate | Resolution |
|---|---|---|
| Pod not Ready, rollout times out | `kubectl -n banking-dev describe pod -l app.kubernetes.io/name=transaction-api` | Fix probe path / resources; see guide scenario 19 |
| CrashLoopBackOff | `kubectl -n banking-dev logs deploy/transaction-api --previous` | Config error or OOM; scenario 15 |
| ImagePullBackOff | `kubectl -n banking-dev get events --sort-by=.lastTimestamp | tail` | Tag/repo or node IAM; scenario 14 |
| Smoke test fails | `bash scripts/smoke-test.sh --app transaction-api`; `curl localhost:8083/api/v1/info` | Scenario 20 |
| `mvn verify` fails locally | `java -version` (must be 21); `mvn -v` | Install JDK 21; scenario 3/4 |
| Empty dataset (`/api/v1/info` counts 0) | `kubectl -n banking-dev get cm transaction-api-config -o yaml | grep DATA` | BANKING_DATA_ENABLED=true; sizes identical in all backends |
| Transfers return 503 | `kubectl -n banking-dev exec deploy/transaction-api -- wget -qO- http://account-api:8082/actuator/health/readiness` | Deploy account-api / check DNS; scenario 17 |

## Useful commands

```bash
kubectl -n banking-dev get deploy,pods,svc,endpoints -l app.kubernetes.io/name=transaction-api -o wide
kubectl -n banking-dev logs deploy/transaction-api --tail=100
helm -n banking-dev history transaction-api
helm -n banking-dev rollback transaction-api <REVISION> --wait
kubectl -n banking-dev port-forward svc/transaction-api 8083:8083
```
