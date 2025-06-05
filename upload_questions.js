// Firebase Admin SDK를 사용한 질문 업로드 스크립트
// 사용법: node upload_questions.js

const admin = require('firebase-admin');
const fs = require('fs');

// Firebase 서비스 계정 키 파일 경로
// Firebase Console > 프로젝트 설정 > 서비스 계정에서 다운로드
const serviceAccount = require('./path-to-your-service-account-key.json');

// Firebase Admin 초기화
admin.initializeApp({
  credential: admin.credential.cert(serviceAccount),
  databaseURL: 'https://your-project-id.firebaseio.com' // 실제 프로젝트 URL로 변경
});

const db = admin.database();

// 질문 데이터 읽기
const questionsData = JSON.parse(fs.readFileSync('./firebase_questions.json', 'utf8'));

// Firebase에 질문 업로드
async function uploadQuestions() {
  try {
    const ref = db.ref('questions');
    
    // 기존 데이터 삭제 (선택사항)
    // await ref.remove();
    
    // 질문 업로드
    await ref.set(questionsData.questions);
    
    console.log('✅ 질문이 성공적으로 업로드되었습니다!');
    console.log(`총 ${Object.keys(questionsData.questions).length}개의 질문이 업로드되었습니다.`);
    
    // 업로드 확인
    const snapshot = await ref.once('value');
    console.log('\n업로드된 질문 샘플:');
    const questions = snapshot.val();
    for (let i = 1; i <= 5; i++) {
      console.log(`Day ${i}: ${questions[`day${i}`].text}`);
    }
    
    process.exit(0);
  } catch (error) {
    console.error('❌ 업로드 중 오류 발생:', error);
    process.exit(1);
  }
}

uploadQuestions();