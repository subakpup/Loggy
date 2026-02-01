pipeline {
  agent any

  options {
    timestamps()
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '30'))
  }

  parameters {
    string(name: 'ROLLBACK_TAG', defaultValue: '', description: '롤백할 태그(커밋 SHA 8자리). 비우면 최신 커밋으로 배포')
  }

  environment {
    SERVER_REPO_DIR = "/home/ubuntu/apps/S14P11C208"
    COMPOSE_DIR     = "/home/ubuntu/apps"
    PROJECT_NAME    = "loggy-app"
    HEALTH_URL      = "https://i14c208.p.ssafy.io/health"
    KEEP_IMAGES     = "20"
  }

  stages {

    stage('Init flags') {
      steps {
        script {
          env.IS_ROLLBACK    = (params.ROLLBACK_TAG ?: "").trim() ? "true" : "false"
          env.FRONT_CHANGED  = "true"
          env.BACK_CHANGED   = "true"
          env.DEPLOY_TAG     = ""
          env.PREV_TAG       = ""
          echo "IS_ROLLBACK=${env.IS_ROLLBACK}"
        }
      }
    }

    stage('Read previous deploy tag') {
      steps {
        sh '''
          set +e
          if [ -f /home/ubuntu/apps/.deploy_tag ]; then
            cat /home/ubuntu/apps/.deploy_tag > /tmp/prev_tag
          else
            echo "" > /tmp/prev_tag
          fi
        '''
        script {
          env.PREV_TAG = sh(script: "cat /tmp/prev_tag | tr -d ' \n\r\t'", returnStdout: true).trim()
          echo "PREV_TAG=${env.PREV_TAG}"
        }
      }
    }

    stage('Update repo on server (git fetch/reset)') {
      when { expression { env.IS_ROLLBACK != "true" } }
      steps {
        sh '''
          git config --global --add safe.directory /home/ubuntu/apps/S14P11C208

          set -e
          cd /home/ubuntu/apps/S14P11C208

          git fetch origin release
          git reset --hard origin/release
          git clean -fd

          echo "== server repo HEAD =="
          git rev-parse --short=8 HEAD > /tmp/new_tag
          cat /tmp/new_tag
        '''
        script {
          env.DEPLOY_TAG = sh(script: "cat /tmp/new_tag", returnStdout: true).trim()
          echo "DEPLOY_TAG(from server HEAD)=${env.DEPLOY_TAG}"
        }
      }
    }

    stage('Select DEPLOY_TAG (rollback)') {
      when { expression { env.IS_ROLLBACK == "true" } }
      steps {
        script {
          env.DEPLOY_TAG = (params.ROLLBACK_TAG ?: "").trim()
          if (!env.DEPLOY_TAG) {
            error("ROLLBACK_TAG is empty but IS_ROLLBACK=true (should not happen).")
          }
          echo "DEPLOY_TAG(rollback)=${env.DEPLOY_TAG}"
        }
      }
    }

    // ✅ 추가: 롤백 태그 이미지 존재 검사
    stage('Validate rollback images exist') {
      when { expression { env.IS_ROLLBACK == "true" } }
      steps {
        sh '''
          set -e

          echo "== validate rollback images =="
          echo "DEPLOY_TAG=$DEPLOY_TAG"

          missing=0

          if ! docker image inspect "loggy-backend:$DEPLOY_TAG" >/dev/null 2>&1; then
            echo "❌ Missing image: loggy-backend:$DEPLOY_TAG"
            missing=1
          else
            echo "✅ Found image: loggy-backend:$DEPLOY_TAG"
          fi

          if ! docker image inspect "loggy-ai:$DEPLOY_TAG" >/dev/null 2>&1; then
            echo "❌ Missing image: loggy-ai:$DEPLOY_TAG"
            missing=1
          else
            echo "✅ Found image: loggy-ai:$DEPLOY_TAG"
          fi

          if [ "$missing" -eq 1 ]; then
            echo ""
            echo "ROLLBACK FAILED: one or more images do not exist on this host."
            echo "Hint: check available tags with:"
            echo "  docker images --format '{{.Repository}}:{{.Tag}}\\t{{.CreatedSince}}' | grep -E '^loggy-(backend|ai):'"
            echo ""
            exit 2
          fi
        '''
      }
    }

    stage('Detect Changes (frontend/backend)') {
      when { expression { env.IS_ROLLBACK != "true" } }
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps/S14P11C208

          prev="${PREV_TAG}"
          now="${DEPLOY_TAG}"

          if [ -z "$prev" ]; then
            echo "FRONT_CHANGED=true" > /tmp/change_flags
            echo "BACK_CHANGED=true"  >> /tmp/change_flags
            exit 0
          fi

          if ! git rev-parse -q --verify "$prev^{commit}" >/dev/null 2>&1; then
            echo "FRONT_CHANGED=true" > /tmp/change_flags
            echo "BACK_CHANGED=true"  >> /tmp/change_flags
            exit 0
          fi
          if ! git rev-parse -q --verify "$now^{commit}" >/dev/null 2>&1; then
            echo "FRONT_CHANGED=true" > /tmp/change_flags
            echo "BACK_CHANGED=true"  >> /tmp/change_flags
            exit 0
          fi

          changed=$(git diff --name-only "$prev" "$now" || true)

          echo "$changed" | grep -q '^frontend/' && fc=true || fc=false
          echo "$changed" | grep -q '^backend/'  && bc=true || bc=false

          echo "FRONT_CHANGED=$fc" > /tmp/change_flags
          echo "BACK_CHANGED=$bc"  >> /tmp/change_flags
        '''
        script {
          def flags = sh(script: "cat /tmp/change_flags", returnStdout: true).trim().split("\n")
          for (line in flags) {
            if (line.startsWith("FRONT_CHANGED=")) env.FRONT_CHANGED = line.split("=")[1].trim()
            if (line.startsWith("BACK_CHANGED="))  env.BACK_CHANGED  = line.split("=")[1].trim()
          }
          echo "FRONT_CHANGED=${env.FRONT_CHANGED}"
          echo "BACK_CHANGED=${env.BACK_CHANGED}"
        }
      }
    }

    stage('Write .env to /apps') {
      steps {
        withCredentials([file(credentialsId: 'prod-env', variable: 'ENV_FILE')]) {
          sh '''
            set -e
            cp "$ENV_FILE" /home/ubuntu/apps/.env
            chmod 600 /home/ubuntu/apps/.env
          '''
        }
      }
    }

    stage('Build frontend dist (pnpm)') {
      when { expression { env.IS_ROLLBACK != "true" && env.FRONT_CHANGED == "true" } }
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

    stage('Build backend JAR (Gradle)') {
      when { expression { env.IS_ROLLBACK != "true" && env.BACK_CHANGED == "true" } }
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps/S14P11C208/backend

          chmod +x ./gradlew
          ./gradlew clean build -x test

          ls -al build/libs | head -n 10
        '''
      }
    }

    stage('Compose build & deploy') {
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps

          echo "$DEPLOY_TAG" > .deploy_tag

          DEPLOY_TAG="$DEPLOY_TAG" docker compose -p "$PROJECT_NAME" -f docker-compose.yml config >/dev/null

          if [ "$IS_ROLLBACK" = "true" ]; then
            echo "== ROLLBACK MODE: skip build, just up -d with existing images =="
            DEPLOY_TAG="$DEPLOY_TAG" docker compose -p "$PROJECT_NAME" -f docker-compose.yml up -d
          else
            echo "== DEPLOY MODE: build backend/ai tagged images then up -d =="
            DEPLOY_TAG="$DEPLOY_TAG" docker compose -p "$PROJECT_NAME" -f docker-compose.yml build backend ai
            DEPLOY_TAG="$DEPLOY_TAG" docker compose -p "$PROJECT_NAME" -f docker-compose.yml up -d
          fi

          docker compose -p "$PROJECT_NAME" -f docker-compose.yml ps
        '''
      }
    }

    stage('Health Check') {
      steps {
        sh '''
          set -e
          for i in $(seq 1 15); do
            code=$(curl -k -s -o /dev/null -w "%{http_code}" "$HEALTH_URL" || true)
            echo "health=$code"
            if [ "$code" = "200" ]; then exit 0; fi
            sleep 4
          done
          exit 1
        '''
      }
    }

    stage('Set Jenkins build description') {
      steps {
        script {
          currentBuild.description = "DEPLOY_TAG=${env.DEPLOY_TAG}" + (env.IS_ROLLBACK == "true" ? " (ROLLBACK)" : "")
        }
      }
    }

    stage('Cleanup images (keep last 20 tags)') {
      when { expression { env.IS_ROLLBACK != "true" } }
      steps {
        sh '''
          set -e

          keep="${KEEP_IMAGES:-20}"

          cleanup_repo() {
            repo="$1"
            echo "== cleanup: $repo (keep $keep) =="

            tags_to_remove=$(docker images "$repo" --format '{{.Tag}}\t{{.CreatedAt}}' \
              | awk '$1 != "<none>" {print $0}' \
              | sort -rk2 \
              | awk 'NR>k {print $1}' k="$keep" \
              | uniq)

            if [ -z "$tags_to_remove" ]; then
              echo "nothing to remove for $repo"
              return 0
            fi

            echo "$tags_to_remove" | while read -r tag; do
              echo "remove: $repo:$tag"
              docker image rm -f "$repo:$tag" || true
            done
          }

          cleanup_repo "loggy-backend"
          cleanup_repo "loggy-ai"

          docker image prune -f || true
        '''
      }
    }
  }

  post {
    failure {
      sh '''
        set +e
        cd /home/ubuntu/apps || exit 0
        docker compose -p "$PROJECT_NAME" ps || true
        docker compose -p "$PROJECT_NAME" logs --tail=200 backend ai || true
        cat /home/ubuntu/apps/.deploy_tag 2>/dev/null || true
      '''
    }
  }
}
