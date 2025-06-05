# Firebase에 질문 업로드하기

## 방법 1: Firebase Console 사용 (가장 쉬운 방법)

1. [Firebase Console](https://console.firebase.google.com) 접속
2. 프로젝트 선택
3. 왼쪽 메뉴에서 **Realtime Database** 클릭
4. 데이터베이스 화면 우측 상단 점 3개 메뉴 클릭
5. **JSON 가져오기** 선택
6. `firebase_questions.json` 파일 선택
7. 업로드 완료!

## 방법 2: Node.js 스크립트 사용

### 1. 준비사항
```bash
# Firebase Admin SDK 설치
npm install firebase-admin
```

### 2. 서비스 계정 키 다운로드
1. Firebase Console > 프로젝트 설정 > 서비스 계정
2. "새 비공개 키 생성" 클릭
3. 다운로드한 JSON 파일을 프로젝트 폴더에 저장

### 3. 스크립트 설정
`upload_questions.js` 파일에서:
- `serviceAccount`: 다운로드한 서비스 계정 키 파일 경로로 변경
- `databaseURL`: 실제 Firebase 프로젝트 URL로 변경

### 4. 실행
```bash
node upload_questions.js
```

## 데이터 구조
Firebase에 다음과 같은 구조로 저장됩니다:
```
questions/
  day1/
    text: "오늘 하루 중 가장 행복했던 순간은 언제였나요?"
  day2/
    text: "상대방의 어떤 모습이 가장 사랑스러운가요?"
  ...
  day100/
    text: "100일 동안 함께해줘서 고마워요. 앞으로의 목표는?"
```

## 주의사항
- 서비스 계정 키 파일은 절대 Git에 커밋하지 마세요
- `.gitignore`에 추가하세요: `*-service-account-key.json`
- 질문은 100개가 준비되어 있으며, 100일 이후는 다시 1일부터 반복됩니다