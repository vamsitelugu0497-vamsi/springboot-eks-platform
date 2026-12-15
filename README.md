<<<<<<< HEAD
# Spring Boot EKS Microservices CI/CD Project 🚀

Same CI/CD stack as `springboot-eks-cicd-project` (GitHub → Jenkins → Maven → Docker Hub → AWS EKS),
now split into **3 microservices** in one repository (monorepo, one Jenkins pipeline).

## Architecture

```text
                      Internet
                          │
                AWS LoadBalancer (port 80)
                          │
                ┌─────────▼──────────┐
                │  gateway-service   │  :8080  UI + /api/* endpoints
                └───┬────────────┬───┘
     http://employee-service   http://department-service   (Kubernetes DNS, ClusterIP)
                    │            │
        ┌───────────▼──┐   ┌─────▼────────────┐
        │ employee-    │   │ department-      │
        │ service :8081│   │ service :8082    │
        └──────────────┘   └──────────────────┘
```

| Service | Port | K8s Service type | Endpoints |
|---|---|---|---|
| gateway-service | 8080 | LoadBalancer | `/`, `/api/employees`, `/api/departments`, `/api/employee-details`, `/health`, `/actuator/health` |
| employee-service | 8081 | ClusterIP | `/employees`, `/employees/{id}`, `/employees/health`, `/employees/version` |
| department-service | 8082 | ClusterIP | `/departments`, `/departments/{id}`, `/departments/health`, `/departments/version` |

Only the gateway is exposed publicly. It calls the other two over cluster DNS and joins their data in
`/api/employee-details`.

## CI/CD flow

```text
GitHub push → Webhook → Jenkins
   → mvn clean package (all 3 modules + tests)
   → SonarQube (optional, RUN_SONAR parameter)
   → docker build ×3 → docker push ×3 (Docker Hub)
   → aws eks update-kubeconfig
   → sed image tag → kubectl apply (namespace, configmap, employee, department, gateway)
   → rollout status for each deployment
```

## Project structure

```text
springboot-eks-microservices
├── pom.xml                      (parent, 3 modules)
├── employee-service/            (src, pom.xml, Dockerfile)
├── department-service/          (src, pom.xml, Dockerfile)
├── gateway-service/             (src, pom.xml, Dockerfile)
├── kubernetes/
│   ├── namespace.yml
│   ├── configmap.yml            (shared config + service URLs)
│   ├── employee-service/        (deployment, service, hpa)
│   ├── department-service/      (deployment, service, hpa)
│   └── gateway-service/         (deployment, service, hpa)
├── terraform/                   (VPC + EKS)
├── docker-compose.yml           (local run)
└── Jenkinsfile
```

## Run locally

```bash
mvn clean package
docker compose up --build
# open http://localhost:8080
```

Without Docker, run each service in its own terminal:

```bash
java -jar employee-service/target/*.jar
java -jar department-service/target/*.jar
java -jar gateway-service/target/*.jar
```

## Deploy

1. `cd terraform && terraform init && terraform apply` (creates VPC + EKS `devops-eks`).
2. In Jenkins: add `dockerhub` credentials, make sure the Jenkins user has AWS credentials, and
   create a Pipeline job pointing to this repo with a GitHub webhook trigger.
3. Push to `main`. After the pipeline finishes:

```bash
kubectl get svc gateway-service -n devops     # open the EXTERNAL-IP in a browser
```

## Things to know

* **Node size:** Terraform now uses `t3.medium` instead of `t3.micro`. A `t3.micro` node can only run
  about 4 pods, and this project runs 6 app pods plus EKS system pods.
* **HPA** needs the Kubernetes metrics-server installed in the cluster:
  `kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml`
* Change `DOCKERHUB_USER` and the Git URL in the `Jenkinsfile` if your names differ.
* Images are tagged with `${BUILD_NUMBER}`. Manifests keep the `replaceImageTag` placeholder and the pipeline replaces it at deploy time.
* Probes use Spring Boot Actuator (`/actuator/health/liveness` and `/readiness`).
* Services use in-memory data (same as the original project). Add a database per service later if needed.

## Author

**Telugu Vamsi**: Site Reliability Engineer (SRE) | AWS | Kubernetes | Jenkins | Terraform | Docker
=======
# Spring Boot EKS Platform

AWS EKS infrastructure and CI/CD deployment platform.

## Technology Stack

- AWS EKS
- Terraform
- Jenkins
- Jenkins Shared Library
- Docker
- Kubernetes
- Docker Hub
- Prometheus
- Grafana

## Architecture

GitHub -> Jenkins -> Maven -> Docker -> Docker Hub -> AWS EKS

## Deployment

The platform deploys three Spring Boot microservices:

1. Employee Service
2. Department Service
3. Gateway Service
>>>>>>> d9b959f0822abe56701e76f1060471fb3231ee42
