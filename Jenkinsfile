pipeline {
  agent any

  options {
    timestamps()
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '30'))
  }

  environment {
    DEPLOY_BASE   = "/home/ubuntu/apps"
    APP_DIR       = "/home/ubuntu/apps/S14P11C208"
    FRONT_DIR     = "/home/ubuntu/apps/S14P11C208/frontend"
    BACK_DIR      = "/home/ubuntu/apps/S14P11C208/backend"

    COMPOSE_DIR   = "/home/ubuntu/apps"
    COMPOSE_FILE  = "docker-compose.yml"
    PROJECT_NAME  = "loggy-app"

    HEALTH_URL    = "https://i14c208.p.ssafy.io/health"
  }

  stages {

    stage('Checkout') {
      steps {
        checkout scm
      }
    }

    stage('Detect Changes') {
      steps {
        script {
          def changes = sh(
            script: "git diff --name-only HEAD~1",
            returnStdout: true
          ).trim()

          env.FRONT_CHANGED = changes.contains("frontend/") ? "true" : "false"
          env.BACK_CHANGED  = changes.contains("backend/") ? "true" : "false"

          echo "Frontend changed: ${env.FRONT_CHANGED}"
          echo "Backend changed : ${env.BACK_CHANGED}"
        }
      }
    }

    stage('Sync repo to /apps') {
      steps {
        sh '''
          set -e
          mkdir -p /home/ubuntu/apps/S14P11C208

          rsync -a --delete \
            --exclude ".git" \
            --exclude "node_modules" \
            --exclude "dist" \
            --exclude "build" \
            ./ /home/ubuntu/apps/S14P11C208/
        '''
      }
    }

    stage('Write .env') {
      steps {
        withCredentials([file(credentialsId: 'prod-env', variable: 'ENV_FILE')]) {
          sh '''
            cp "$ENV_FILE" /home/ubuntu/apps/.env
            chmod 600 /home/ubuntu/apps/.env
          '''
        }
      }
    }

    stage('Build frontend (pnpm)') {
      when {
        expression { env.FRONT_CHANGED == "true" }
      }
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps/S14P11C208/frontend

          docker run --rm \
            -u $(id -u):$(id -g) \
            -v "$PWD":/work \
            -w /work \
            node:20-bullseye \
            bash -lc "corepack enable && corepack prepare pnpm@latest --activate && pnpm install && pnpm build"

          ls -al dist | head -n 20
        '''
      }
    }

    stage('Build backend JAR') {
      when {
        expression { env.BACK_CHANGED == "true" }
      }
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps/S14P11C208/backend

          chmod +x ./gradlew
          ./gradlew clean build -x test

          ls -al build/libs | head -n 20
        '''
      }
    }

    stage('Compose build & deploy') {
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps

          docker compose -p "$PROJECT_NAME" -f docker-compose.yml config >/dev/null
          docker compose -p "$PROJECT_NAME" -f docker-compose.yml build
          docker compose -p "$PROJECT_NAME" -f docker-compose.yml up -d

          docker compose -p "$PROJECT_NAME" ps
        '''
      }
    }

    stage('Health Check') {
      steps {
        sh '''
          for i in $(seq 1 15); do
            code=$(curl -s -o /dev/null -w "%{http_code}" "$HEALTH_URL" || true)
            echo "health=$code"
            if [ "$code" = "200" ]; then exit 0; fi
            sleep 4
          done
          exit 1
        '''
      }
    }
  }

  post {
    failure {
      sh '''
        cd /home/ubuntu/apps
        docker compose -p "$PROJECT_NAME" ps || true
        docker compose -p "$PROJECT_NAME" logs --tail=200 backend ai || true
      '''
    }
  }
}
