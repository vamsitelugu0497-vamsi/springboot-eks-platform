pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
        timestamps()
        disableConcurrentBuilds()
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

        SERVICES = 'employee-service department-service gateway-service'

        AWS_REGION  = 'us-east-1'
        EKS_CLUSTER = 'devops-eks'
        NAMESPACE   = 'devops'

        AWS_SHARED_CREDENTIALS_FILE = '/var/lib/jenkins/.aws/credentials'
        AWS_CONFIG_FILE = '/var/lib/jenkins/.aws/config'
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
                sh '''
                    set -e

                    echo "Building Spring Boot microservices"

                    if [ -f pom.xml ]; then
                        mvn clean package
                    else
                        for svc in $SERVICES; do
                            if [ ! -f "$svc/pom.xml" ]; then
                                echo "ERROR: $svc/pom.xml not found"
                                exit 1
                            fi

                            echo "Building $svc"
                            mvn -f "$svc/pom.xml" clean package
                        done
                    fi
                '''
            }
        }

        stage('SonarQube Scan') {
            when {
                expression { params.RUN_SONAR }
            }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'mvn sonar:sonar'
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh '''
                    set -e

                    for svc in $SERVICES; do
                        echo "Building Docker image: $svc"

                        if [ ! -f "$svc/Dockerfile" ]; then
                            echo "ERROR: Dockerfile not found for $svc"
                            exit 1
                        fi

                        docker build \
                            -t $DOCKERHUB_USER/$svc:${BUILD_NUMBER} \
                            "$svc"
                    done
                '''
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
                                echo "Pushing $svc to Docker Hub"

                                docker push \
                                    $DOCKERHUB_USER/$svc:${BUILD_NUMBER}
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

                    echo "Checking AWS identity"
                    aws sts get-caller-identity

                    echo "Updating kubeconfig"
                    aws eks update-kubeconfig \
                        --region $AWS_REGION \
                        --name $EKS_CLUSTER

                    echo "Checking Kubernetes API connectivity"
                    kubectl get --raw=/version

                    echo "Checking namespace deployment permissions"

                    for resource in deployments services configmaps; do
                        RESULT=$(kubectl auth can-i create $resource -n $NAMESPACE)

                        echo "Create $resource: $RESULT"

                        if [ "$RESULT" != "yes" ]; then
                            echo "ERROR: Jenkins cannot create $resource in $NAMESPACE"
                            exit 1
                        fi
                    done

                    RESULT=$(kubectl auth can-i patch deployments -n $NAMESPACE)

                    if [ "$RESULT" != "yes" ]; then
                        echo "ERROR: Jenkins cannot update deployments"
                        exit 1
                    fi
                '''
            }
        }

        stage('Update Manifests') {
            steps {
                sh '''
                    set -e

                    echo "Updating Docker image tags"

                    for svc in $SERVICES; do
                        FILE="kubernetes/$svc/deployment.yml"

                        if [ ! -f "$FILE" ]; then
                            echo "ERROR: $FILE not found"
                            exit 1
                        fi

                        sed -i \
                            "s/replaceImageTag/${BUILD_NUMBER}/g" \
                            "$FILE"
                    done

                    echo "Updated image references:"
                    grep -rn "image:" kubernetes/
                '''
            }
        }

        stage('Deploy To EKS') {
            steps {
                sh '''
                    set -e

                    echo "Deploying ConfigMap"
                    kubectl apply \
                        -n $NAMESPACE \
                        -f kubernetes/configmap.yml

                    for svc in $SERVICES; do
                        echo "Deploying $svc"

                        kubectl apply \
                            -n $NAMESPACE \
                            -f kubernetes/$svc/
                    done
                '''
            }
        }

        stage('Verify Deployment') {
            steps {
                sh '''
                    set -e

                    echo "Waiting for deployments"

                    for svc in $SERVICES; do
                        kubectl rollout status \
                            deployment/$svc \
                            -n $NAMESPACE \
                            --timeout=180s
                    done

                    echo "Deployment status"
                    kubectl get deployments -n $NAMESPACE

                    echo "Pod status"
                    kubectl get pods -n $NAMESPACE

                    echo "Service status"
                    kubectl get services -n $NAMESPACE

                    echo "HPA status"
                    kubectl get hpa -n $NAMESPACE
                '''
            }
        }
    }

    post {
        success {
            echo 'All three microservices deployed successfully to EKS!'
        }

        failure {
            echo 'Pipeline failed. Check the failed stage in Console Output.'
        }

        always {
            echo 'Jenkins pipeline execution completed.'
        }
    }
}
