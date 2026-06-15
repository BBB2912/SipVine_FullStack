pipeline { agent any
tools {
        // These names must match your Jenkins Global Tool settings exactly
        jdk 'JDK_25'
        maven 'Maven_3'
    }
stages {

    stage('Verify Project Location') {
        steps {
            bat '''
            echo ===== VERIFYING PROJECT STRUCTURE =====
            dir

            if not exist SipVine (
                exit /b 1
            )

            if not exist backend (
                exit /b 1
            )

            echo ===== PROJECT VERIFIED =====
            '''
        }
    }

    stage('Clean Previous Builds') {
        steps {
            bat '''
            cd backend
            mvn -s  clean
            '''
        }
    }

    stage('Frontend Install') {
        steps {
            bat '''
            cd SipVine
            npm install
            '''
        }
    }

    stage('Frontend Build') {
        steps {
            bat '''
            cd SipVine
            npm run build
            '''
        }
    }

    stage('Backend Compile') {
        steps {
            bat '''
            cd backend
            mvn -s compile
            '''
        }
    }

    stage('Execute Test Cases and Generate JaCoCo Report') {
        steps {
            bat '''
            cd SipVine
            mvn -s  test jacoco:report
            '''
        }
    }

    stage('Package Executable Application') {
        steps {
            bat '''
            cd backend
            mvn -s  package
            '''
        }
    }

    stage('Archive Test Results and Coverage Report') {
        steps {

            junit allowEmptyResults: true,
                  testResults: '**/surefire-reports/*.xml'

            archiveArtifacts artifacts: '**/target/*.war',
                             fingerprint: true,
                             allowEmptyArchive: true

            archiveArtifacts artifacts: '**/target/site/jacoco/**',
                             fingerprint: true,
                             allowEmptyArchive: true

            echo '===== REPORTS ARCHIVED ====='
        }
    }

    stage('Deploy') {
        steps {
            bat '''
            echo ===== DEPLOYMENT EXECUTED =====
            '''
        }
    }
}

post {

    success {
        echo 'Pipeline SUCCESS'
    }

    failure {
        echo 'Pipeline FAILED'
    }

    always {
        echo 'Pipeline execution completed'
    }
}
}

