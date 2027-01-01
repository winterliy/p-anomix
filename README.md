# p-anomix

JDK 25 환경에서 `./gradlew clean build`를 실행하고 `build/libs/p-anomix-0.1.0-SNAPSHOT.jar`를 Paper 26.3의 plugins 폴더에 넣은 후 서버를 재시작합니다. 첫 실행에는 Kotlin 표준 라이브러리 다운로드가 필요합니다.

## 장소와 연주자

`panomix.manage` 권한이 필요합니다. 설정은 config.yml에 저장되며 서버 전체가 같은 입력 모드를 사용합니다.

1. X축으로 폭 8, 높이 7블록의 빈 공간 중앙 바닥에서 `/ix ground 1 연습장`을 실행합니다. 북쪽을 보고 플레이하면 왼쪽부터 번호가 증가합니다.
2. `/ix player 1 add Steve`로 선수를 등록합니다. 온라인 이름 또는 UUID를 사용합니다. `/ix player 1 delete Steve`로 해제합니다.
3. `/ix pianist 1 Alex`로 연주자를 지정합니다. `/ix pianist 1`로 해제합니다.
4. `/ix native on`이면 연주자의 1~4, 6~9번 핫바 입력으로 노트가 생성됩니다. `/ix native off`이면 Navier의 MIDI 번호를 8로 나눈 나머지를 왼쪽부터 매핑합니다.
5. 선수는 청록색 판정선에서 해당 번호를 누릅니다. 5번 슬롯이 기준이며 입력 후 복귀합니다. 노트는 40틱 동안 내려오고 ±1틱은 PERFECT, ±4틱은 GOOD입니다. 등록 기간에는 월드 어디서든 슬롯이 고정되므로 플레이 후 해제하세요.

네이티브 모드에서 `/ix youtube <https URL>`은 등록된 참가자들에게 브라우저에서 열 수 있는 링크를 보냅니다. 게임 내 자동 재생이나 동기화는 지원하지 않습니다.
