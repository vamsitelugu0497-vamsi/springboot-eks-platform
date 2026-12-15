```groovy
pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
        timestamps()
    }

    parameters {
        booleanParam(
            name: 'RUN_SONAR',
            defaultValue: false,
            description: 'Run SonarQube analysis'
        )
    }

    environment {
        DOCKERHUB_USER = 'vamsi0497'

        SERVICES = 'user-service product-service order-service'

        APP_REPO = 'https://github.com/vamsitelugu0497-vamsi/springboot-eks-microservices.git'

        AWS_REGION  = 'us-east-1'
        EKS_CLUSTER = 'devops-eks'
        NAMESPACE   = 'devops'
    }

    stages {

        stage('Checkout Application') {
            steps {
                dir('app') {
                    git branch: 'main',
                        url: "${APP_REPO}"

                    sh '''
                        echo "Application source:"
                        pwd
                        ls -la

                        echo "Maven projects:"
                        find services -name pom.xml
                    '''
                }
            }
        }

        stage('Build & Test') {
            steps {
                dir('app') {
                    sh '''
                        set -e

                        for svc in $SERVICES; do
                            echo "Building $svc"

                            mvn -f services/$svc/pom.xml clean verify
                        done
                    '''
                }
            }
        }

        stage('SonarQube Scan') {
            when {
                expression {
                    return params.RUN_SONAR
                }
            }
            steps {
                dir('app') {
                    withSonarQubeEnv('sonarqube') {
                        sh '''
                            set -e

                            for svc in $SERVICES; do
                                echo "Scanning $svc"

                                mvn -f services/$svc/pom.xml sonar:sonar
                            done
                        '''
                    }
                }
            }
        }

        stage('Docker Build') {
            steps {
                dir('app') {
                    sh '''
                        set -e

                        for svc in $SERVICES; do
                            echo "Building Docker image: $svc"

                            docker build \
                                -t $DOCKERHUB_USER/$svc:$BUILD_NUMBER \
                                services/$svc
                        done
                    '''
                }
            }
        }

        stage('Docker Push') {
            steps {
                dir('app') {
                    script {
                        docker.withRegistry(
                            'https://index.docker.io/v1/',
                            'dockerhub'
                        ) {
                            sh '''
                                set -e

                                for svc in $SERVICES; do
                                    echo "Pushing $svc"

                                    docker push \
                                        $DOCKERHUB_USER/$svc:$BUILD_NUMBER
                                done
                            '''
                        }
                    }
                }
            }
        }

        stage('Configure EKS') {
            steps {
                sh '''
                    set -e

                    aws sts get-caller-identity

                    aws eks update-kubeconfig \
                        --region $AWS_REGION \
                        --name $EKS_CLUSTER

                    kubectl cluster-info
                    kubectl get nodes
                '''
            }
        }

        stage('Update Manifests') {
            steps {
                dir('app') {
                    sh '''
                        set -e

                        for svc in $SERVICES; do
                            FILE="kubernetes/$svc/deployment.yml"

                            if [ ! -f "$FILE" ]; then
                                echo "Manifest not found: $FILE"
                                exit 1
                            fi

                            sed -i \
                                "s/replaceImageTag/$BUILD_NUMBER/g" \
                                "$FILE"
                        done

                        echo "Updated image references:"
                        grep -rn "image:" kubernetes/
                    '''
                }
            }
        }

        stage('Deploy To EKS') {
            steps {
                dir('app') {
                    sh '''
                        set -e

                        kubectl apply -f kubernetes/namespace.yml

                        kubectl apply -f kubernetes/configmap.yml

                        for svc in $SERVICES; do
                            echo "Deploying $svc"

                            kubectl apply -f kubernetes/$svc/
                        done
                    '''
                }
            }
        }

        stage('Verify Deployment') {
            steps {
                sh '''
                    set -e

                    for svc in $SERVICES; do
                        echo "Checking deployment: $svc"

                        kubectl rollout status \
                            deployment/$svc \
                            -n $NAMESPACE \
                            --timeout=180s
                    done

                    echo "Deployments:"
                    kubectl get deployments -n $NAMESPACE

                    echo "Pods:"
                    kubectl get pods -n $NAMESPACE

                    echo "Services:"
                    kubectl get svc -n $NAMESPACE

                    echo "HPA:"
                    kubectl get hpa -n $NAMESPACE
                '''
            }
        }
    }

    post {
        success {
            echo 'All microservices deployed successfully to EKS!'
        }

        failure {
            echo 'Pipeline failed. Check the failed stage in console output.'
        }

        always {
            echo 'Jenkins pipeline execution completed.'
        }
    }
}
```
