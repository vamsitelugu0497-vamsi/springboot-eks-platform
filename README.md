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
