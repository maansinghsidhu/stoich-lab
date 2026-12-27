# プライバシーポリシー — StoichLab

**発効日:** 2026年12月27日  
**開発者:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**所在地:** 89 Queens Head Road, Birmingham, UK  

## 1. オフラインファーストと強制アカウント不要
StoichLabは、モル質量計算、化学反応式係数調整、限量試薬化学量論、pH滴定曲線ソルバー、周期表軌道レンダリングを**お使いのデバイス上で100%ローカルに処理**します。コアとなる実験室ツールの使用に際し、アカウント作成やログインは一切不要です。

## 2. 権限について
StoichLabは**機密性の高い実行時権限を一切要求しません**（カメラ、連絡先、位置情報、バックグラウンドストレージへのアクセスはありません）。オプションのPro AIラボ写真抽出機能を使用する場合、Androidの権限不要なフォトピッカーを利用するため、明示的に選択した画像のみが処理されます。

## 3. オプションのクラウド同期とAI処理
- **GoogleサインインおよびCloud Firestore同期（オプション）:** Google Credential Manager経由でサインインすることを選択した場合、Firebase認証アイデンティティ (`stoich-lab-ei196`) および同期されたラボワークブックは、`stoich-lab` Firestoreデータベース内のプライベートユーザーパスに厳重に保管されます。
- **Firebase AI Logic (Gemini 2.5 Flash):** Proモードで実験写真や化学反応式のプロンプトを送信した場合、化学量論データを抽出するために、選択されたそのプロンプトまたは画像のみがFirebase AI Logic経由でGoogle Geminiに送信されます。
- **Google Play Billing:** サブスクリプションおよび買い切り版の購入は、Google Playを介して直接処理されます。Northfield Software LTDは決済カード情報を収集・保有しません。

## 4. データ削除とお問い合わせ
ワークブックタブでのローカルデータのいつでもの削除、サインログアウト、または完全なクラウドアカウント・レコード削除の要求は、`maanindersinghsidhu@gmail.com` まで電子メールでお問い合わせください。
