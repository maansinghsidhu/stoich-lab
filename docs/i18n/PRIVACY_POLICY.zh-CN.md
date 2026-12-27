# 隐私政策 — StoichLab

**生效日期:** 2026年12月27日  
**开发商:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**地址:** 89 Queens Head Road, Birmingham, UK  

## 1. 离线优先与免强制登录
StoichLab 的摩尔质量解析、化学方程式配平、限量试剂化学计量、pH 滴定曲线求解及周期表轨道渲染均**在您的设备上 100% 本地运行**。使用核心实验工具无需创建账号或强制登录。

## 2. 权限说明
StoichLab **不请求任何敏感的运行时权限**（无相机、通讯录、位置或后台存储访问权限）。当您使用可选的 Pro AI 实验照片提取功能时，应用使用无权限要求的 Android 照片选择器，因此仅处理您明确选择的那张图片。

## 3. 可选云同步与 AI 处理
- **Google 登录与 Cloud Firestore 云同步（可选）:** 如果您选择通过 Google Credential Manager 登录，您的 Firebase 身份 (`stoich-lab-ei196`) 及同步的实验工作簿将严格保存在 `stoich-lab` Firestore 数据库中的您的专属私有路径下。
- **Firebase AI Logic (Gemini 2.5 Flash):** 当您在 Pro 模式下提交实验照片或方程式提示词时，系统仅将该特定提示词或图片通过 Firebase AI Logic 发送给 Google Gemini 以提取化学计量数据。
- **Google Play 计费:** 订阅和永久买断服务由 Google Play 直接处理。Northfield Software LTD 不收集或存储任何支付卡信息。

## 4. 数据删除与联系方式
您可以随时在“工作簿”标签页中删除本地工作簿、退出登录，或发送电子邮件至 `maanindersinghsidhu@gmail.com` 请求彻底删除云端账号及记录。
