pipeline {

    agent any

    parameters {
        booleanParam(name: 'RUN_SONAR', defaultValue: false,
                     description: 'Run SonarQube analysis (needs a SonarQube server named "sonarqube" in Jenkins)')
    }

    environment {
        DOCKERHUB_USER = "vamsi0497"
        SERVICES       = "employee-service department-service gateway-service"
        AWS_REGION     = "us-east-1"
        EKS_CLUSTER    = "devops-eks"

        AWS_SHARED_CREDENTIALS_FILE = "/var/lib/jenkins/.aws/credentials"
        AWS_CONFIG_FILE             = "/var/lib/jenkins/.aws/config"
    }

    stages {

        stage('Checkout') {
            steps {
                git branch: 'main',
                    url: 'https://github.com/vamsitelugu0497-vamsi/springboot-eks-microservices.git'
            }
        }

        stage('Build & Test') {
            steps {
                // builds all three modules from the parent pom
                sh 'mvn clean package'
            }
        }

        stage('SonarQube Scan') {
            when { expression { params.RUN_SONAR } }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'mvn sonar:sonar'
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh '''
                for svc in $SERVICES; do
                    echo "Building image for $svc"
                    docker build -t $DOCKERHUB_USER/$svc:${BUILD_NUMBER} $svc
                done
                '''
            }
        }

        stage('Docker Push') {
            steps {
                script {
                    docker.withRegistry('https://index.docker.io/v1/', 'dockerhub') {
                        sh '''
                        for svc in $SERVICES; do
                            docker push $DOCKERHUB_USER/$svc:${BUILD_NUMBER}
                        done
                        '''
                    }
                }
            }
        }

        stage('Configure EKS') {
            steps {
                sh '''
                aws sts get-caller-identity
                aws eks update-kubeconfig --region ${AWS_REGION} --name ${EKS_CLUSTER}
                '''
            }
        }

        stage('Update Manifests') {
            steps {
                sh '''
                for svc in $SERVICES; do
                    sed -i "s/replaceImageTag/${BUILD_NUMBER}/g" kubernetes/$svc/deployment.yml
                done
                grep -rn "image:" kubernetes/
                '''
            }
        }

        stage('Deploy To EKS') {
            steps {
                // backends first, gateway last (it depends on them)
                sh '''
                kubectl apply -f kubernetes/namespace.yml
                kubectl apply -f kubernetes/configmap.yml

                for svc in employee-service department-service gateway-service; do
                    kubectl apply -f kubernetes/$svc/
                done
                '''
            }
        }

        stage('Verify Deployment') {
            steps {
                sh '''
                for svc in $SERVICES; do
                    kubectl rollout status deployment/$svc -n devops --timeout=180s
                done

                kubectl get deployments -n devops
                kubectl get pods -n devops
                kubectl get svc -n devops
                kubectl get hpa -n devops
                '''
            }
        }
    }

    post {
        success {
            echo 'All 3 microservices deployed successfully to EKS'
        }
        failure {
            echo 'Pipeline failed'
        }
    }
}
