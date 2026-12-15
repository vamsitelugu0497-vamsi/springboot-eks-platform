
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
        JAVA_HOME = '/usr/lib/jvm/java-21-amazon-corretto.x86_64'
        DOCKERHUB_USER = 'vamsi0497'

        SERVICES = 'user-service product-service order-service'

        APP_REPO = 'https://github.com/vamsitelugu0497-vamsi/springboot-eks-microservices.git'

        AWS_REGION = 'us-east-1'
        EKS_CLUSTER = 'devops-eks'
        NAMESPACE = 'devops'
    }

    stages {

        stage('Checkout Application') {
            steps {
                dir('app') {
                    git branch: 'main', url: "${APP_REPO}"

                    sh '''
                        echo "Application checkout successful"
                        find services -name pom.xml
                    '''
                }
            }
        }

        stage('Check Java Environment') {
            steps {
                sh '''
                    export JAVA_HOME=/usr/lib/jvm/java-21-amazon-corretto.x86_64
                    export PATH="$JAVA_HOME/bin:$PATH"

                    echo "===== JAVA VERSION ====="
                    java -version
                    javac -version

                    echo "===== MAVEN VERSION ====="
                    mvn -version

                    echo "===== JAVA COMPILER CHECK ====="
                    test "$(javac -version 2>&1 | awk '{print $2}' | cut -d. -f1)" -ge 21
                '''
            }
        }

        stage('Build & Test') {
            steps {
                dir('app') {
                    sh '''
                        set -e

                        export JAVA_HOME=/usr/lib/jvm/java-21-amazon-corretto.x86_64
                        export PATH="$JAVA_HOME/bin:$PATH"

                        for svc in $SERVICES; do
                            echo "Building $svc"

                            mvn -version

                            mvn -f services/$svc/pom.xml clean verify
                        done
                    '''
                }
            }
        }

        stage('SonarQube Scan') {
            when {
                expression { return params.RUN_SONAR }
            }

            steps {
                dir('app') {
                    withSonarQubeEnv('sonarqube') {
                        sh '''
                            set -e

                            export JAVA_HOME=/usr/lib/jvm/java-21-amazon-corretto.x86_64
                            export PATH="$JAVA_HOME/bin:$PATH"

                            for svc in $SERVICES; do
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
                            echo "Building Docker image for $svc"

                            if [ ! -f "services/$svc/Dockerfile" ]; then
                                echo "Dockerfile not found: services/$svc/Dockerfile"
                                exit 1
                            fi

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
                script {
                    docker.withRegistry(
                        'https://index.docker.io/v1/',
                        'dockerhub'
                    ) {
                        sh '''
                            set -e

                            for svc in $SERVICES; do
                                docker push \
                                    $DOCKERHUB_USER/$svc:$BUILD_NUMBER
                            done
                        '''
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
                        kubectl rollout status \
                            deployment/$svc \
                            -n $NAMESPACE \
                            --timeout=180s
                    done

                    echo "===== DEPLOYMENTS ====="
                    kubectl get deployments -n $NAMESPACE

                    echo "===== PODS ====="
                    kubectl get pods -n $NAMESPACE

                    echo "===== SERVICES ====="
                    kubectl get svc -n $NAMESPACE
                '''
            }
        }
    }

    post {
        success {
            echo 'All microservices deployed successfully to EKS!'
        }

        failure {
            echo 'Pipeline failed. Check the failed stage in Console Output.'
        }

        always {
            echo 'Jenkins pipeline execution completed.'
        }
    }
}
