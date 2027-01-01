# p-anomix

Navier 연동 및 네이티브 8레인 리듬 게임을 위한 Kotlin 개발 골격입니다. 실제 운영 기능은 아직 구현 전입니다.

JDK 25에서 `./gradlew clean build` 실행 후 `build/libs/p-anomix-0.1.0-SNAPSHOT.jar`를 Paper 26.3 서버의 `plugins/`에 넣고 재시작합니다. 첫 실행에는 Kotlin 표준 라이브러리 다운로드가 필요합니다.

## 운영자 명령

`panomix.manage` 권한으로 설정합니다. 모든 설정은 메모리에만 유지됩니다.

- `/ix ground <index> <name>` 현재 위치에 장소 등록 또는 갱신
- `/ix player <index> <add|delete> <player>` 온라인 이름 또는 UUID로 선수 관리
- `/ix pianist <index> [player]` 연주자 지정, 생략 시 해제
- `/ix native <on|off>` 서버 공통 입력 모드 설정 (기본 off)

## 구현 예정

Navier 모드에서는 MIDI 입력을, 네이티브 모드에서는 지정 연주자의 1~4·6~9번 슬롯을 노트로 변환합니다. 선수는 같은 8개 슬롯으로 낙하 노트를 판정하고 입력 후 5번으로 복귀합니다. 아직 입력 처리, 화면, 판정, YouTube 링크 재생은 연결되지 않았습니다.
