# 개인정보 처리방침 — StoichLab

**시행일:** 2026년 12월 27일  
**개발사:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**주소:** 89 Queens Head Road, Birmingham, UK  

## 1. 오프라인 우선 및 강제 계정 없음
StoichLab은 몰 질량 파싱, 화학 반응식 균형 조정, 한계 반응물 화학양론, pH 적정 곡선 풀이, 주기율표 오비탈 렌더링을 **사용자의 기기에서 100% 로컬로 수행**합니다. 핵심 실험실 도구를 사용하는 데 계정 생성이나 로그인이 전혀 필요하지 않습니다.

## 2. 권한 안내
StoichLab은 **민감한 런타임 권한을 전혀 요청하지 않습니다** (카메라, 연락처, 위치, 백그라운드 저장소 접근 없음). 선택적 Pro AI 실험실 사진 추출기를 사용할 때, 안드로이드의 권한 없는 포토 피커를 사용하여 명시적으로 선택한 이미지만 처리됩니다.

## 3. 선택적 클라우드 동기화 및 AI 처리
- **Google 로그인 및 Cloud Firestore 동기화 (선택 사항):** Google Credential Manager를 통해 로그인하기로 선택한 경우, Firebase 인증 ID (`stoich-lab-ei196`) 및 동기화된 실험실 워크북은 `stoich-lab` Firestore 데이터베이스 내의 개인 사용자 경로에 엄격하게 저장됩니다.
- **Firebase AI Logic (Gemini 2.5 Flash):** Pro 모드에서 실험 사진 또는 반응식 프롬프트를 제출하면, 화학양론 데이터를 추출하기 위해 선택한 해당 프롬프트 또는 이미지만 Firebase AI Logic을 통해 Google Gemini로 전송됩니다.
- **Google Play Billing:** 구독 및 평생 이용권 구매는 Google Play를 통해 직접 처리됩니다. Northfield Software LTD는 결제 카드 정보를 수집하거나 보유하지 않습니다.

## 4. 데이터 삭제 및 문의
워크북 탭에서 언제든지 로컬 워크북을 삭제하거나, 로그아웃하거나, 완전한 클라우드 계정/레코드 삭제를 요청하려면 `maanindersinghsidhu@gmail.com`으로 이메일을 보내주세요.
