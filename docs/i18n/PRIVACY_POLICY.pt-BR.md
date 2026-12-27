# Política de Privacidade — StoichLab

**Data de Vigência:** 27 de dezembro de 2026  
**Desenvolvedor:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Endereço:** 89 Queens Head Road, Birmingham, Reino Unido  

## 1. Funcionamento Offline e Sem Conta Obrigatória
O StoichLab realiza a análise de massa molar, o balanceamento de equações químicas, a estequiometria de reagentes limitantes, a resolução de curvas de titulação de pH e a renderização orbital periódica **100% localmente no seu dispositivo**. Você nunca precisa criar uma conta ou fazer login para usar as ferramentas principais de laboratório.

## 2. Permissões
O StoichLab solicita **zero permissões sensíveis em tempo de execução** (sem câmera, contatos, localização ou acesso a armazenamento em segundo plano). Ao usar o extrator opcional de fotos Pro com IA, o StoichLab utiliza o seletor de fotos do Android (sem permissões), garantindo que apenas a imagem selecionada explicitamente seja processada.

## 3. Sincronização em Nuvem Opcional e Processamento de IA
- **Login com o Google e Sincronização com o Cloud Firestore (Opcional):** Se você optar por entrar via Google Credential Manager, sua identidade do Firebase Authentication (`stoich-lab-ei196`) e os cadernos sincronizados serão armazenados estritamente sob o seu caminho de usuário privado no banco de dados Firestore do `stoich-lab`.
- **Firebase AI Logic (Gemini 2.5 Flash):** Ao enviar uma foto de laboratório ou um problema estequiométrico no modo Pro, apenas essa imagem ou texto selecionado é enviado ao Google Gemini através do Firebase AI Logic para extrair os dados estequiométricos.
- **Faturamento do Google Play:** Assinaturas e desbloqueios vitalícios são processados diretamente pelo Google Play. A Northfield Software LTD não coleta nem armazena dados de cartões de pagamento.

## 4. Exclusão de Dados e Contato
Você pode excluir os cadernos locais a qualquer momento dentro da aba Cadernos, sair da conta ou solicitar a exclusão completa de sua conta na nuvem e registros enviando um e-mail para `maanindersinghsidhu@gmail.com`.
