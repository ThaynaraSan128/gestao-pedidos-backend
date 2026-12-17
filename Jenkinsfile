void migrateTiDb(String urlCredentialId, String accountCredentialId) {
    withCredentials([
        string(credentialsId: urlCredentialId, variable: 'FLYWAY_URL'),
        usernamePassword(
            credentialsId: accountCredentialId,
            usernameVariable: 'FLYWAY_USER',
            passwordVariable: 'FLYWAY_PASSWORD'
        )
    ]) {
        sh(label: 'Aplicar e validar migrações Flyway', script: '''
            set +x
            case "$FLYWAY_URL" in
                *[?@#]*) echo 'A URL JDBC deve estar sem parâmetros e credenciais.' >&2; exit 1 ;;
                jdbc:mysql://*/*) ;;
                *) echo 'Cadastre a URL JDBC MySQL com host e banco.' >&2; exit 1 ;;
            esac

            export FLYWAY_URL="${FLYWAY_URL}?sslMode=VERIFY_IDENTITY"
            mvn -B -Ptidb-migrations flyway:migrate flyway:validate
        ''')
    }
}

pipeline {
    agent {
        docker {
            image 'maven:3.9-eclipse-temurin-17'
            // O gateway da bridge interna aponta para o daemon DinD.
            args '--add-host=docker:host-gateway -v /certs/client:/certs/client:ro -e DOCKER_HOST=tcp://docker:2376 -e DOCKER_TLS_VERIFY=1 -e DOCKER_CERT_PATH=/certs/client'
        }
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        disableRestartFromStage()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build Maven e testes') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Validar artefato') {
            steps {
                sh 'ls -lh target/*.jar'
            }
        }

        stage('Publicar DSV') {
            when {
                allOf {
                    not { changeRequest() }
                    branch pattern: 'develop', comparator: 'EQUALS'
                }
            }
            stages {
                stage('Migrar banco DSV') {
                    steps {
                        migrateTiDb('flyway-dsv-url', 'flyway-dsv-account')
                    }
                }
                stage('Deploy DSV') {
                    steps {
                        withCredentials([
                            string(
                                credentialsId: 'render-dsv-deploy-hook',
                                variable: 'RENDER_DEPLOY_HOOK'
                            )
                        ]) {
                            sh 'set +x\ncurl --fail --silent --show-error --request POST "$RENDER_DEPLOY_HOOK"'
                        }
                    }
                }
            }
        }

        stage('Publicar HMG') {
            when {
                allOf {
                    not { changeRequest() }
                    branch pattern: 'release/*', comparator: 'GLOB'
                    // Ativar após avaliar o banco e o histórico de HMG.
                    expression { false }
                }
            }
            stages {
                stage('Migrar banco HMG') {
                    steps {
                        migrateTiDb('flyway-hmg-url', 'flyway-hmg-account')
                    }
                }
                stage('Deploy HMG') {
                    steps {
                        withCredentials([
                            string(
                                credentialsId: 'render-hmg-deploy-hook',
                                variable: 'RENDER_DEPLOY_HOOK'
                            )
                        ]) {
                            sh 'set +x\ncurl --fail --silent --show-error --request POST "$RENDER_DEPLOY_HOOK"'
                        }
                    }
                }
            }
        }
    }

    post {
        success {
            echo 'Pipeline executada com sucesso!'
        }

        failure {
            echo 'Falha na pipeline.'
        }
    }
}
