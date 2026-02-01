pipeline {
  agent any

  options {
    timestamps()
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '30'))
  }

  parameters {
    string(name: 'ROLLBACK_TAG', defaultValue: '', description: '롤백할 태그(커밋 SHA 8자리). 비우면 최신(현재 체크아웃된) 커밋으로 배포')
  }

  environment {
    // 호스트(EC2) 배포 루트
    COMPOSE_DIR     = "/home/ubuntu/apps"
    PROJECT_NAME    = "loggy-app"
    HEALTH_URL      = "https://i14c208.p.ssafy.io/health"
    KEEP_IMAGES     = "20"

    // 호스트 build context 고정 경로
    BUILDCTX_BACKEND = "/home/ubuntu/apps/buildctx/backend"
    BUILDCTX_AI      = "/home/ubuntu/apps/buildctx/ai"
    FRONT_DIST_DIR   = "/home/ubuntu/apps/frontend-dist"
  }

  stages {
    //환경변수 초기화
    stage('Init flags') {
      steps {
        script {
          env.IS_ROLLBACK   = (params.ROLLBACK_TAG ?: "").trim() ? "true" : "false"

          // 변경 감지 플래그 (기본 true로 두고, Detect 단계에서 계산)
          env.FRONT_CHANGED = "true"
          env.BACK_CHANGED  = "true"
          env.AI_CHANGED    = "true"
          //이번 배포태그 / 이전 배포태그
          env.DEPLOY_TAG    = ""
          env.PREV_TAG      = ""

          echo "IS_ROLLBACK=${env.IS_ROLLBACK}"
        }
      }
    }
    //직전 배포 태그 읽어오기 (어떤 커밋으로 바뀌었는지 알기 위해)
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
          env.PREV_TAG = sh(script: "cat /tmp/prev_tag | tr -d ' \\n\\r\\t'", returnStdout: true).trim()
          echo "PREV_TAG=${env.PREV_TAG}"
        }
      }
    }
    // 롤백 아닐때
    stage('Select DEPLOY_TAG (deploy)') {
      when { expression { env.IS_ROLLBACK != "true" } }
      steps {
        // ✅ workspace는 이미 checkout scm으로 최신 release를 가져온 상태(Declarative: Checkout SCM)
        sh '''
          set -e
          git rev-parse --short=8 HEAD > /tmp/new_tag
          cat /tmp/new_tag
        '''
        script {
          env.DEPLOY_TAG = sh(script: "cat /tmp/new_tag", returnStdout: true).trim()
          echo "DEPLOY_TAG(from workspace HEAD)=${env.DEPLOY_TAG}"
        }
      }
    }
    //롤백일때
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
    //롤백일때 (태그 없으면 롤백 실패 처리)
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
    //롤백 아닐때 프론트/백/ai중 어떤게 바뀌었는지 계산
    stage('Detect Changes (frontend/backend/ai)') {
      when { expression { env.IS_ROLLBACK != "true" } }
      steps {
        sh '''
          set -e

          prev="${PREV_TAG}"
          now="${DEPLOY_TAG}"

          # 기본값 (안전)
          fc=true
          bc=true
          ac=true

          if [ -z "$prev" ]; then
            echo "no prev tag -> build all"
          else
            if git rev-parse -q --verify "$prev^{commit}" >/dev/null 2>&1 \
              && git rev-parse -q --verify "$now^{commit}" >/dev/null 2>&1; then

              changed=$(git diff --name-only "$prev" "$now" || true)

              echo "$changed" | grep -q '^frontend/' && fc=true || fc=false
              echo "$changed" | grep -q '^backend/'  && bc=true || bc=false
              echo "$changed" | grep -q '^ai/'       && ac=true || ac=false
            else
              echo "prev/now commit not found in workspace -> build all"
            fi
          fi

          echo "FRONT_CHANGED=$fc" > /tmp/change_flags
          echo "BACK_CHANGED=$bc"  >> /tmp/change_flags
          echo "AI_CHANGED=$ac"    >> /tmp/change_flags
        '''
        script {
          def flags = sh(script: "cat /tmp/change_flags", returnStdout: true).trim().split("\n")
          for (line in flags) {
            if (line.startsWith("FRONT_CHANGED=")) env.FRONT_CHANGED = line.split("=")[1].trim()
            if (line.startsWith("BACK_CHANGED="))  env.BACK_CHANGED  = line.split("=")[1].trim()
            if (line.startsWith("AI_CHANGED="))    env.AI_CHANGED    = line.split("=")[1].trim()
          }
          echo "FRONT_CHANGED=${env.FRONT_CHANGED}"
          echo "BACK_CHANGED=${env.BACK_CHANGED}"
          echo "AI_CHANGED=${env.AI_CHANGED}"
        }
      }
    }
    //Jenkins Credentials에 있는 prod-env를 꺼내서 ec2로 복사 (매번 덮어쓰기)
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
    //(프론트 변경 있을 때) pnpm으로 frontend 빌드
//     stage('Build frontend dist (pnpm)') {
//       when { expression { env.IS_ROLLBACK != "true" && env.FRONT_CHANGED == "true" } }
//       steps {
//         sh '''
//           set -e
//           cd frontend
//
//           docker run --rm \
//             -u $(id -u):$(id -g) \
//             -v "$PWD":/work \
//             -w /work \
//             node:20-bullseye \
//             bash -lc "corepack enable && corepack prepare pnpm@latest --activate && pnpm install && pnpm build"
//
//           ls -al dist | head -n 20
//         '''
//       }
//     }
    stage('Build frontend dist (pnpm)') {
      when { expression { env.IS_ROLLBACK != "true" && env.FRONT_CHANGED == "true" } }
      steps {
        sh '''
          set -e
          echo "== host (jenkins container) workspace =="
          pwd
          ls -al
          ls -al frontend | head -n 50
          ls -al frontend/package.json || true

          cd frontend
          echo "== host (jenkins container) in frontend =="
          pwd
          ls -al | head -n 50
          ls -al package.json || true

          docker run --rm \
            -v "$PWD":/work \
            -w /work \
            node:20-bullseye \
            bash -lc "echo '== inside node container ==' && pwd && ls -al | head -n 50 && ls -al package.json || true"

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
    //(백엔드 변경시) gradle로 backend 빌드
    stage('Build backend JAR (Gradle)') {
      when { expression { env.IS_ROLLBACK != "true" && env.BACK_CHANGED == "true" } }
      steps {
        sh '''
          set -e
          cd backend

          chmod +x ./gradlew
          ./gradlew clean build -x test

          ls -al build/libs | head -n 10
        '''
      }
    }
    //(롤백 아닐 때) build context와 산출물 싱크 호스트와
    stage('Sync build contexts & artifacts to host') {
      when { expression { env.IS_ROLLBACK != "true" } }
      steps {
        sh '''
          set -e

          # ===== ensure dirs =====
          mkdir -p "${BUILDCTX_BACKEND}/artifacts/backend"
          mkdir -p "${BUILDCTX_AI}"
          mkdir -p "${FRONT_DIST_DIR}"

          # ===== frontend dist -> host static dir (only when changed) =====
          if [ "${FRONT_CHANGED}" = "true" ]; then
            echo "== sync frontend dist -> ${FRONT_DIST_DIR} =="
            rm -rf "${FRONT_DIST_DIR}.tmp"
            mkdir -p "${FRONT_DIST_DIR}.tmp"
            cp -a "frontend/dist/." "${FRONT_DIST_DIR}.tmp/"
            rm -rf "${FRONT_DIST_DIR}"
            mv "${FRONT_DIST_DIR}.tmp" "${FRONT_DIST_DIR}"
          else
            echo "== frontend unchanged: keep existing ${FRONT_DIST_DIR} =="
          fi

          # ===== backend Dockerfile -> host buildctx =====
          echo "== sync backend Dockerfile -> ${BUILDCTX_BACKEND} =="
          cp -f "backend/Dockerfile" "${BUILDCTX_BACKEND}/Dockerfile"

          # ===== backend jar -> host buildctx artifacts (only when changed) =====
          if [ "${BACK_CHANGED}" = "true" ]; then
            echo "== sync backend jar -> ${BUILDCTX_BACKEND}/artifacts/backend/app.jar =="
            JAR=$(ls backend/build/libs/*.jar | grep -v plain | head -n 1)
            if [ -z "$JAR" ]; then
              echo "❌ backend jar not found under backend/build/libs"
              exit 3
            fi
            cp -f "$JAR" "${BUILDCTX_BACKEND}/artifacts/backend/app.jar"
          else
            echo "== backend unchanged: reuse existing app.jar (must exist) =="
            if [ ! -f "${BUILDCTX_BACKEND}/artifacts/backend/app.jar" ]; then
              echo "❌ app.jar missing but BACK_CHANGED=false. First build requires jar."
              exit 4
            fi
          fi

          # ===== ai buildctx sync =====
          # ai는 소스 기반이라, 변경 시 전체를 새로 복사 (Dockerfile 포함)
          if [ "${AI_CHANGED}" = "true" ]; then
            echo "== sync ai source -> ${BUILDCTX_AI} =="
            rm -rf "${BUILDCTX_AI}.tmp"
            mkdir -p "${BUILDCTX_AI}.tmp"
            cp -a "ai/." "${BUILDCTX_AI}.tmp/"
            rm -rf "${BUILDCTX_AI}"
            mv "${BUILDCTX_AI}.tmp" "${BUILDCTX_AI}"
          else
            echo "== ai unchanged: reuse existing ${BUILDCTX_AI} =="
            if [ ! -f "${BUILDCTX_AI}/Dockerfile" ]; then
              echo "❌ ai Dockerfile missing but AI_CHANGED=false. First build requires buildctx."
              exit 5
            fi
          fi

          echo "== host build contexts ready =="
          ls -al "${BUILDCTX_BACKEND}" | head -n 20
          ls -al "${BUILDCTX_AI}" | head -n 20
        '''
      }
    }
    //배포 실행
    stage('Compose build & deploy') {
      steps {
        sh '''
          set -e
          cd /home/ubuntu/apps

          # 배포 태그 기록
          echo "$DEPLOY_TAG" > .deploy_tag

          # compose 파일 유효성
          DEPLOY_TAG="$DEPLOY_TAG" docker compose -p "$PROJECT_NAME" -f docker-compose.yml config >/dev/null

          if [ "$IS_ROLLBACK" = "true" ]; then
            echo "== ROLLBACK MODE: skip build, just up -d with existing images =="
            DEPLOY_TAG="$DEPLOY_TAG" docker compose -p "$PROJECT_NAME" -f docker-compose.yml up -d
          else
            echo "== DEPLOY MODE: build tagged images then up -d =="

            # 태그 기반 롤백을 유지하려면, 변경이 없어도 새 태그 이미지는 생성되어야 함.
            # 단, 컴파일/소스복사는 위에서 스킵 가능.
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
