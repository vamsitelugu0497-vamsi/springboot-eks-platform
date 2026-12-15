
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

        SERVICES = 'employee-service department-service gateway-service'

        AWS_REGION  = 'us-east-1'
        EKS_CLUSTER = 'devops-eks'
        NAMESPACE   = 'devops'

        AWS_SHARED_CREDENTIALS_FILE = '/var/lib/jenkins/.aws/credentials'
        AWS_CONFIG_FILE = '/var/lib/jenkins/.aws/config'
    }

    stages {

        // 1. CHECKOUT
        stage('Checkout') {
            steps {
                git branch: 'main',
                    url: 'https://github.com/vamsitelugu0497-vamsi/springboot-eks-microservices.git'

                sh '''
                    echo "Workspace: $(pwd)"
                    echo "Project structure:"
                    ls -la
                    echo "Maven POM files:"
                    find . -name pom.xml -not -path '*/.git/*'
                '''
            }
        }

        // 2. BUILD AND TEST
        stage('Build & Test') {
            steps {
                sh '''
                    set -e

                    if [ -f pom.xml ]; then

                        echo "Parent POM found. Building all modules."

                        mvn -f pom.xml clean package

                    else

                        echo "No root POM found. Building individual services."

                        for svc in $SERVICES; do

                            if [ -f "$svc/pom.xml" ]; then
                                echo "Building $svc"
                                mvn -f "$svc/pom.xml" clean package
                            else
                                echo "ERROR: pom.xml not found for $svc"
                                exit 1
                            fi

                        done

                    fi
                '''
            }
        }

        // 3. SONARQUBE
        stage('SonarQube Scan') {
            when {
                expression {
                    return params.RUN_SONAR
                }
            }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh '''
                        if [ -f pom.xml ]; then
                            mvn -f pom.xml sonar:sonar
                        else
                            for svc in $SERVICES; do
                                mvn -f "$svc/pom.xml" sonar:sonar
                            done
                        fi
                    '''
                }
            }
        }

        // 4. DOCKER BUILD
        stage('Docker Build') {
            steps {
                sh '''
                    set -e

                    for svc in $SERVICES; do

                        echo "Building Docker image for $svc"

                        docker build \
                            -t $DOCKERHUB_USER/$svc:${BUILD_NUMBER} \
                            $svc

                    done
                '''
            }
        }

        // 5. DOCKER PUSH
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

                                echo "Pushing $svc"

                                docker push \
                                    $DOCKERHUB_USER/$svc:${BUILD_NUMBER}

                            done
                        '''
                    }
                }
            }
        }

        // 6. CONFIGURE EKS
        stage('Configure EKS') {
            steps {
                sh '''
                    set -e

                    aws sts get-caller-identity

                    aws eks update-kubeconfig \
                        --region $AWS_REGION \
                        --name $EKS_CLUSTER

                    kubectl cluster-info
                '''
            }
        }

        // 7. UPDATE KUBERNETES MANIFESTS
        stage('Update Manifests') {
            steps {
                sh '''
                    set -e

                    for svc in $SERVICES; do

                        FILE="kubernetes/$svc/deployment.yml"

                        if [ ! -f "$FILE" ]; then
                            echo "ERROR: Manifest not found: $FILE"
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

        // 8. DEPLOY TO EKS
        stage('Deploy To EKS') {
            steps {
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

        // 9. VERIFY DEPLOYMENT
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

                    echo "Deployment status:"
                    kubectl get deployments -n $NAMESPACE

                    echo "Pod status:"
                    kubectl get pods -n $NAMESPACE

                    echo "Service status:"
                    kubectl get svc -n $NAMESPACE

                    echo "HPA status:"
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
