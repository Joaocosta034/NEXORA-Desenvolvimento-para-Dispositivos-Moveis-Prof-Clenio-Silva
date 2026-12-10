package com.nexora.mobile;

import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.graphics.Bitmap;
import org.json.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicReference;

/** Verificação isolada: todas as respostas são simuladas; não grava na nuvem. */
public final class AdminChecks extends Instrumentation {
    private MainActivity a;
    private FakeApi api;
    private int passed;
    private String checks;
    @Override public void onCreate(Bundle arguments){
        super.onCreate(arguments);
        checks = arguments == null ? null : arguments.getString("checks");
        start();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Intent intent=new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a=(MainActivity)startActivitySync(intent);api=new FakeApi();
            if ("cadastroLogin".equals(checks)) {
                checkLoginLayout();
                main(() -> find("Ainda não tem conta? Crie a sua agora").performClick());
                waitText("Escolha seu perfil");
                waitText("Inquilino");
                waitText("Prestador de serviços");
                main(() -> check(find("Gestor") == null && find("Proprietário") == null && find("Administrador") == null,
                    "Cadastros administrativos devem ficar fora da tela pública"));
                main(() -> find("Inquilino").performClick());
                waitShown("Nome completo");
                main(() -> {
                    EditText nome = field("Nome completo");
                    nome.onCreateInputConnection(new android.view.inputmethod.EditorInfo())
                        .commitText("Gabriele Jordão", 1);
                    check("Gabriele Jordão".contentEquals(nome.getText()), "O teclado deve preservar o nome com acento");
                });
                preencherCadastroInquilino("00000000000", "1");
                main(() -> {
                    check(field("CPF").getError().toString().contains("CPF inválido"), "Aponte o CPF inválido");
                    check(field("ID do imóvel").getError().toString().contains("NX-XXXXX-XXXXX"), "Aponte o formato do ID");
                });
                result.putString("stream", "\nLogin e seleção de cadastro público verificados.\n");
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("maintenanceLive".equals(checks)) {
                checkMaintenanceLive();
                result.putString("stream", "\nFluxo de manutenção validado no Android com a API local.\n");
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("loginAndOccurrence".equals(checks) || "initialPassword".equals(checks)) checkLoginLayout();
            main(() -> {a.api=api;a.token="teste-isolado";a.role="ADMINISTRADOR";a.account=obj("{\"id\":1,\"nome\":\"Conta de Teste\",\"email\":\"teste@example.invalid\",\"perfil\":\"ADMINISTRADOR\"}");a.dashboard();});
            if ("navigation".equals(checks)) {
                checkNavigationAndDocuments();
                result.putString("stream", "\nVerificações de navegação e documentos concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("demo".equals(checks)) {
                checkOccurrenceAndAudit();
                result.putString("stream", "\nVerificações de ocorrência e auditoria concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("occurrences".equals(checks)) {
                checkOccurrenceScreens();
                result.putString("stream", "\nVerificações de filtros e formulário concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("propertyHistory".equals(checks)) {
                checkPropertyHistory();
                result.putString("stream", "\nVerificações do histórico do imóvel concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("linkPreview".equals(checks)) {
                checkLinkPreview();
                result.putString("stream", "\nVerificações de prévia do vínculo concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("contractDetail".equals(checks)) {
                checkContractDetail();
                result.putString("stream", "\nVerificações do detalhe do contrato concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("orderDetail".equals(checks)) {
                checkOrderDetail();
                result.putString("stream", "\nVerificações do detalhe da ordem concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("adminPanel".equals(checks)) {
                checkAdminPanel();
                result.putString("stream", "\nPainel administrativo verificado e capturado.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("sharedDesign".equals(checks)) {
                checkSharedDesign();
                result.putString("stream", "\nIdentidade compartilhada verificada nos cinco perfis.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("occurrenceAnalysis".equals(checks)) {
                checkOccurrenceAnalysis();
                result.putString("stream", "\nAnálise da ocorrência verificada.\n");
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("profileGuide".equals(checks)) {
                checkProfileGuide();
                result.putString("stream", "\nGuia por perfil e navegação verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("appearance".equals(checks)) {
                checkAppearance();
                result.putString("stream", "\nTema, acessibilidade e persistência verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("profileAndProperty".equals(checks)) {
                checkProfileAndProperty();
                result.putString("stream", "\nPerfil e Meu imóvel verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("notifications".equals(checks)) {
                checkNotifications();
                result.putString("stream", "\nVerificações de notificações concluídas: " + passed + ".\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("loginAndOccurrence".equals(checks)) {
                checkNewOccurrenceLayout();
                result.putString("stream", "\nLogin e formulário de ocorrência verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("auditCharts".equals(checks)) {
                checkAuditCharts();
                result.putString("stream", "\nGráficos e filtros de auditoria verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("deactivateUser".equals(checks)) {
                checkDeactivateUser();
                result.putString("stream", "\nDesativação e proteção da própria conta verificadas.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("userDocuments".equals(checks)) {
                checkUserDocuments();
                result.putString("stream", "\nCadastro PF/PJ e consulta mascarada verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            if ("initialPassword".equals(checks)) {
                checkInitialPassword();
                result.putString("stream", "\nSenha inicial e olho do login verificados.\n");
                result.putInt("passed", passed);
                finish(Activity.RESULT_OK, result);
                return;
            }
            waitText("Ver todas as ocorrências");check(find("Usuários ativos")!=null,"Painel com usuários ativos");passed++;
            main(() -> a.admin.contractForm(null));waitText("Salvar contrato");
            main(() -> {field("Número do contrato").setText("CT-TESTE");field("Data inicial").setText("2026-12-10");field("Data final").setText("2026-12-01");field("Aluguel mensal (R$)").setText("1500,00");field("Dia de vencimento (1 a 31)").setText("10");find("Salvar contrato").performClick();});
            check(api.body==null,"Datas inválidas não podem ser enviadas");passed++;
            main(() -> {field("Data final").setText("2027-12-10");find("Salvar contrato").performClick();});waitText("Cadastrar contrato");
            check(api.body!=null&&api.body.getLong("proprietarioId")==2&&api.body.getLong("inquilinoId")==3,"Participantes devem vir dos seletores");
            check(api.body.getInt("diaVencimento")==10&&"POST".equals(api.method),"Cadastro deve montar o contrato");passed++;
            main(() -> a.admin.audit());waitText("Registros na seleção");
            check(api.auditPages>=2,"Auditoria deve consultar mais de uma página");
            check(find("101")!=null,"Total deve incluir as duas páginas");
            JSONArray rows=new JSONArray().put(obj("{\"id\":9,\"acao\":\"LOGIN\",\"entidadeAfetada\":\"Seguranca\"}"));
            check(a.admin.filter(rows,"CADASTRO","Todo o período","").length()==0,"Filtro de ação deve restringir o resultado");
            check(AdminArea.csv(" =1+1").startsWith("\"'"),"CSV deve tratar fórmulas");passed++;
            main(() -> a.admin.companies());waitText("Empresa Teste");main(() -> findDescription("Empresa Teste.").performClick());waitText("Editar razão social");main(() -> find("Editar razão social").performClick());waitText("Salvar empresa");
            check(!field("CNPJ (14 dígitos)").isEnabled(),"CNPJ deve estar bloqueado na edição");passed++;
            main(() -> {a.role="GESTOR";a.select("ocorrencias");});waitText("Ocorrências");waitForIdleSync();check(findDescription("Nova ocorrência")==null,"Gestor não recebe botão de ocorrência de inquilino");
            main(() -> {a.role="INQUILINO";a.select("perfil");});waitText("Perfil: Inquilino");check(find("Usuários")==null&&find("Auditoria")==null,"Navegação deve respeitar perfil");passed++;
            main(() -> {a.role="ADMINISTRADOR";a.admin.help();});waitText("Ajustar texto e contraste");
            main(() -> find("Ajustar texto e contraste").performClick());waitText("Aplicar alterações");
            main(() -> {((SeekBar)findDescription("Tamanho do texto")).setProgress(2);find("Aplicar alterações").performClick();});
            waitForIdleSync();check(Ui.textSizeLevel(a)==2,"Preferência deve persistir");
            main(() -> a.getSharedPreferences("acessibilidade",0).edit().clear().commit());passed++;
            main(() -> {a.role="ADMINISTRADOR";a.select("inicio");});waitText("Ver todas as ocorrências");
            java.util.concurrent.CountDownLatch frames=new java.util.concurrent.CountDownLatch(1);
            main(() -> a.getWindow().getDecorView().postOnAnimation(() -> a.getWindow().getDecorView().postOnAnimation(frames::countDown)));
            frames.await(3,java.util.concurrent.TimeUnit.SECONDS);
            Bitmap screenshot=getUiAutomation().takeScreenshot();
            if(screenshot!=null){File image=new File(a.getExternalFilesDir(null),"admin-review.png");try(FileOutputStream out=new FileOutputStream(image)){screenshot.compress(Bitmap.CompressFormat.PNG,100,out);}screenshot.recycle();}
            result.putString("stream","\nVerificações concluídas: "+passed+". Nenhuma chamada real à API.\n");result.putInt("passed",passed);finish(Activity.RESULT_OK,result);
        }catch(Throwable error){result.putString("stream","Falha após "+passed+" verificações: "+android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,result);}
    }
    private void checkInitialPassword() throws Exception {
        main(() -> a.admin.users());
        waitText("Proprietário Teste");
        main(() -> find("Cadastrar usuário").performClick());
        waitText("Este ambiente ainda não aceita CPF ou CNPJ neste cadastro.");
        main(() -> {
            field("Nome").setText("Inquilino fictício");
            field("E-mail").setText("inquilino-teste@example.invalid");
            EditText password = field("Senha inicial");
            check(password.getTransformationMethod() != null, "Senha inicial deve começar oculta");
            findDescription("Mostrar senha").performClick();
            check(password.getTransformationMethod() == null, "O olho deve revelar a senha inicial");
            findDescription("Ocultar senha").performClick();
            check(password.getTransformationMethod() != null, "O olho deve ocultar a senha inicial");
        });
        passed++;

        String[][] cases = {
                {"Aa1!", "Pelo menos 8 caracteres"},
                {"abcdefg1!", "Uma letra maiúscula"},
                {"ABCDEFG1!", "Uma letra minúscula"},
                {"Abcdefgh!", "Um número"},
                {"Abcdefg1 ", "Um caractere especial"}
        };
        for (String[] scenario : cases) {
            main(() -> {
                field("Senha inicial").setText(scenario[0]);
                check(find("Pendente — " + scenario[1]) != null, "Requisito pendente deve aparecer em tempo real");
                find("Cadastrar usuário").performClick();
            });
            waitText("A senha inicial precisa atender a todos os requisitos.");
            check(api.body == null, "Senha inválida não deve chegar à API");
            passed++;
        }

        String valid = "TesteFicticio8!";
        main(() -> {
            field("Senha inicial").setText(valid);
            for (String[] scenario : cases) {
                check(find("Atendido — " + scenario[1]) != null, "Requisito atendido deve aparecer em tempo real");
            }
            find("Cadastrar usuário").performClick();
        });
        tapDialogButton("Cadastrar");
        waitText("Usuários");
        check("POST".equals(api.method) && api.body != null && valid.equals(api.body.optString("senha")),
                "A API simulada deve receber a senha fictícia válida");
        passed++;
    }

    private void checkUserDocuments() throws Exception {
        api.userDocumentExamples = true;
        main(() -> a.admin.users());
        waitText("Prestadora Demonstrativa");
        main(() -> find("Cadastrar usuário").performClick());
        waitText("Novo usuário");
        waitShown("CPF");
        main(() -> {
            check(field("CPF").isShown() && !findDescription("Tipo de pessoa").isShown(),
                    "Inquilino deve informar CPF");
            ((Spinner)findDescription("Perfil")).setSelection(1);
        });
        waitForIdleSync();
        main(() -> {
            check(findDescription("Tipo de pessoa").isShown(), "Proprietário deve escolher tipo de pessoa");
            ((Spinner)findDescription("Tipo de pessoa")).setSelection(1);
        });
        waitText("CNPJ");
        main(() -> {
            field("CNPJ").setText("12345678000190");
            ((Spinner)findDescription("Perfil")).setSelection(3);
        });
        waitText("CPF");
        main(() -> check(field("CPF").getText().length() == 0 && !findDescription("Tipo de pessoa").isShown(),
                "Gestor deve usar CPF e limpar o CNPJ anterior"));
        passed++;

        main(() -> {
            field("Nome").setText("Gestor Fictício");
            field("E-mail").setText("gestor-ficticio@example.invalid");
            field("Senha inicial").setText("EntradaFicticia123!");
            find("Cadastrar usuário").performClick();
        });
        waitText("Informe um CPF com 11 dígitos.");
        main(() -> {field("CPF").setText("12345678909"); find("Cadastrar usuário").performClick();});
        tapDialogButton("Cadastrar");
        waitText("Usuários");
        check("PF".equals(api.body.optString("tipoPessoa")) && "GESTOR".equals(api.body.optString("perfil"))
                && api.body.optString("documento").length() == 11, "Cadastro PF deve enviar um único CPF");
        passed++;

        waitText("Prestadora Demonstrativa");
        main(() -> find("Cadastrar usuário").performClick());
        waitShown("CPF");
        main(() -> ((Spinner)findDescription("Perfil")).setSelection(2));
        waitForIdleSync();
        main(() -> ((Spinner)findDescription("Tipo de pessoa")).setSelection(1));
        waitText("CNPJ");
        main(() -> {
            field("Nome").setText("Prestadora Fictícia");
            field("E-mail").setText("prestadora-ficticia@example.invalid");
            field("Senha inicial").setText("EntradaFicticia123!");
            field("CNPJ").setText("12345678000195");
            find("Cadastrar usuário").performClick();
        });
        tapDialogButton("Cadastrar");
        waitText("Usuários");
        check("PJ".equals(api.body.optString("tipoPessoa")) && "PRESTADOR".equals(api.body.optString("perfil"))
                && api.body.optString("documento").length() == 14, "Cadastro PJ deve enviar um único CNPJ");
        passed++;

        waitText("Prestadora Demonstrativa");
        main(() -> findDescription("Prestadora Demonstrativa. ").performClick());
        waitText("Editar usuário");
        main(() -> find("Editar usuário").performClick());
        waitText("Ver documentos mascarados");
        main(() -> find("Ver documentos mascarados").performClick());
        waitText("CNPJ: **.***.***/****-95");
        main(() -> check(findDescription("CNPJ") == null, "A edição não deve oferecer campo de documento"));
        passed++;

        api.userDocumentExamples = false;
        main(() -> a.admin.users());
        waitText("Proprietário Teste");
        main(() -> find("Cadastrar usuário").performClick());
        waitText("Este ambiente ainda não aceita CPF ou CNPJ neste cadastro.");
        main(() -> check(!field("CPF").isShown(), "A API anterior não deve receber documento"));
        passed++;
    }

    private void waitShown(String description) throws Exception {
        for (int attempt = 0; attempt < 100; attempt++) {
            waitForIdleSync();
            View view = findDescription(description);
            if (view != null && view.isShown()) return;
            Thread.sleep(100);
        }
        throw new AssertionError("Campo não exibido: " + description);
    }

    private void checkDeactivateUser() throws Exception {
        api.deactivationExample = true;
        main(() -> a.admin.users());
        waitText("Admin Demonstração");
        main(() -> findDescription("Admin Demonstração. ").performClick());
        waitText("Cadastro do usuário");
        main(() -> check(find("Desativar usuário") == null, "A própria conta não pode oferecer desativação"));
        passed++;
        goBack(true);

        waitText("Gestor Demonstração");
        main(() -> findDescription("Gestor Demonstração. ").performClick());
        waitText("Senha cadastrada");
        main(() -> find("Ver documentos mascarados").performClick());
        waitText("CPF: não disponível\nCNPJ: **.***.***/0001-**");
        waitText("Desativar usuário");
        main(() -> find("Desativar usuário").performClick());
        tapDialogButton("Desativar");
        waitText("Cadastrar gestor e imobiliária");
        check("/api/v1/usuarios/5".equals(api.changedPath) && "PUT".equals(api.method),
                "A desativação deve usar o PUT de edição");
        JSONObject body = api.body;
        check(body != null && !body.getBoolean("ativo") && "Gestor Demonstração".equals(body.getString("nome"))
                        && !body.has("email") && !body.has("perfil") && !body.has("senha"),
                "O envio deve desativar a conta e preservar os dados existentes");
        passed++;

        main(() -> ((Spinner) findDescription("Situação dos usuários")).setSelection(2));
        waitText("Gestor Demonstração");
        main(() -> {
            check(find("Admin Demonstração") == null, "O filtro de inativos deve ocultar contas ativas");
            findDescription("Gestor Demonstração. ").performClick();
        });
        waitText("Situação: Inativo");
        main(() -> check(find("Desativar usuário") == null, "A conta inativa não deve oferecer desativação"));
        passed++;
    }

    private void tapDialogButton(String text) throws Exception {
        android.accessibilityservice.AccessibilityServiceInfo info = getUiAutomation().getServiceInfo();
        info.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
        getUiAutomation().setServiceInfo(info);
        for (int attempt = 0; attempt < 30; attempt++) {
            waitForIdleSync();
            android.view.accessibility.AccessibilityNodeInfo window = getUiAutomation().getRootInActiveWindow();
            if (window != null) {
                for (android.view.accessibility.AccessibilityNodeInfo node : window.findAccessibilityNodeInfosByViewId("android:id/button1")) {
                    if (text.equalsIgnoreCase(String.valueOf(node.getText())) && node.isClickable()
                            && node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)) return;
                }
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Botão da confirmação indisponível: " + text);
    }

    private void checkAuditCharts() throws Exception {
        api.chartExamples = true;
        main(() -> a.admin.audit());
        waitText("Registros na seleção");
        waitText("Usuários distintos");
        waitText("Ações por tipo");
        waitText("Top 5 usuários");
        waitText("Ações por perfil atual do usuário");
        waitText("Tendência mensal (até 6 meses)");
        waitText("Registro 7");
        waitText("Registro 8");
        main(() -> {
            View summary = find("Resumo da seleção");
            ViewParent parent = summary.getParent();
            while (parent != null && !(parent instanceof ScrollView)) parent = parent.getParent();
            check(parent instanceof ScrollView, "Resumo deve ficar na área rolável");
            ScrollView scroll = (ScrollView)parent;
            android.graphics.Rect bounds = new android.graphics.Rect(0, 0, summary.getWidth(), summary.getHeight());
            scroll.offsetDescendantRectToMyCoords(summary, bounds);
            scroll.scrollTo(0, bounds.top);
        });
        capture("auditoria-demo.png");
        passed++;

        main(() -> {
            Spinner action = (Spinner)findDescription("Ação");
            action.setSelection(1);
            find("Aplicar filtros").performClick();
        });
        waitText("Registro 7");
        main(() -> check(find("Registro 8") == null, "O filtro de ação deve excluir o registro de login"));
        passed++;

        main(() -> findDescription("CADASTRO. ").performClick());
        waitText("Detalhe da auditoria");
        waitText("Identificador do log");
        waitText("101");
        goBack(true);
        waitText("Buscar por usuário, ação ou entidade");
        passed++;

        main(() -> {
            field("Buscar por usuário, ação ou entidade").setText("sem-correspondencia");
            find("Aplicar filtros").performClick();
            check(find("Ações por tipo") == null, "O filtro vazio não deve mostrar gráficos sem dados");
        });
        waitText("Nenhum registro para os filtros escolhidos.");
        passed++;
    }

    private void checkLoginLayout() throws Exception {
        waitText("Entrar na conta");
        waitText("Seu perfil é identificado pelo cadastro");
        waitText("Proprietário ou gestor? Entre em contato com a Nexora.");
        main(() -> check(find("Administrador") == null && find("Inquilino") == null,
            "O login não deve exibir botões de perfil"));
        main(() -> {
            EditText password = field("SENHA");
            check(password.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod,
                    "A senha deve iniciar oculta");
            password.setText("SenhaFicticia74");
            findDescription("Mostrar senha").performClick();
            check(password.getTransformationMethod() == null, "O botão deve revelar a senha fictícia");
            findDescription("Ocultar senha").performClick();
            check(password.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod,
                    "O botão deve voltar a ocultar a senha");
            password.setText("");
        });
        capture("login-demo.png");
        passed++;
    }

    private void checkNewOccurrenceLayout() throws Exception {
        api.occurrenceExamples = true;
        main(() -> {a.role = "INQUILINO"; a.select("inicio");});
        waitText("Últimas ocorrências");
        main(() -> findDescription("Nova ocorrência").performClick());
        waitText("Imóvel de demonstração");
        waitText("Registrar ocorrência");
        main(() -> {
            RadioButton paint = (RadioButton)find("Pintura");
            paint.performClick();
            check(paint.isChecked() && !((RadioButton)find("Hidráulica")).isChecked(),
                    "Só uma categoria pode ficar selecionada");
        });
        capture("nova-ocorrencia-demo.png");
        main(() -> {
            field("Descrição").setText("Pintura de demonstração");
            find("Registrar ocorrência").performClick();
        });
        waitText("Buscar ocorrências");
        check("POST".equals(api.method) && api.body != null
                        && "Pintura".equals(api.body.optString("categoria")) && api.body.optLong("imovelId") == 8,
                "A categoria e o imóvel selecionados devem compor o envio simulado");
        passed++;
    }

    private void checkNotifications() throws Exception {
        api.notificationScenario = 1;
        main(() -> a.admin.notifications());
        waitText("Hoje");
        waitText("Anteriores");
        waitText("Orçamento recebido");
        waitText("Serviço concluído");
        main(() -> check(findDescription("Orçamento recebido. ").getContentDescription()
                .toString().endsWith("Não lida"), "Aviso novo deve ser identificado como não lido"));
        capture("notificacoes-demo.png");
        passed++;

        main(() -> findDescription("Orçamento recebido. ").performClick());
        waitText("O orçamento de demonstração está disponível.");
        check(api.notificationRead, "A leitura deve ser confirmada pela API antes de abrir o aviso");
        goBack(false);
        waitText("Orçamento recebido");
        main(() -> check(findDescription("Orçamento recebido. ").getContentDescription()
                .toString().endsWith(". Lida"), "O aviso deve voltar marcado como lido"));
        passed++;

        api.notificationScenario = 2;
        main(() -> a.admin.notifications());
        waitText("Nenhuma notificação recebida");
        passed++;

        api.notificationScenario = 3;
        main(() -> a.admin.notifications());
        waitText("Notificações indisponíveis no ambiente de teste.");
        main(() -> check(find("Nenhuma notificação recebida") == null, "Falha de consulta não deve aparecer como lista vazia"));
        passed++;
    }

    private void checkProfileAndProperty() throws Exception {
        String[][] profiles = {{"ADMINISTRADOR", "Administrador"}, {"GESTOR", "Gestor"},
                {"INQUILINO", "Inquilino"}, {"PROPRIETARIO", "Proprietário"}, {"PRESTADOR", "Prestador"}};
        for (String[] profile : profiles) {
            main(() -> {
                a.role = profile[0];
                a.account = obj("{\"id\":1,\"nome\":\"Marina Demo\",\"email\":\"marina@example.invalid\"}");
                a.select("perfil");
            });
            waitText("Perfil: " + profile[1]);
            waitText("Notificações");
            waitText("Ajuda e suporte");
            waitText("Sair da conta");
            if ("INQUILINO".equals(profile[0])) capture("perfil-demo.png");
            passed++;
        }
        api.historyExamples = true;
        api.singleProperty = true;
        main(() -> {a.role = "INQUILINO"; a.select("imovel");});
        waitText("Apartamento de teste");
        waitText("Dados do vínculo");
        waitText("Vínculo desde: 01/01/2026");
        waitText("Início do contrato: 15/01/2026");
        waitText("Ver histórico de ocorrências");
        capture("meu-imovel-demo.png");
        main(() -> find("Ver histórico de ocorrências").performClick());
        waitText("Vazamento no apartamento");
        goBack(false);
        waitText("Dados do vínculo");
        passed++;

        main(() -> {a.role = "PROPRIETARIO"; a.select("imoveis");});
        waitText("Imóvel Teste");
        main(() -> findDescription("Imóvel Teste. ").performClick());
        waitText("Ver histórico de ocorrências");
        main(() -> find("Ver histórico de ocorrências").performClick());
        waitText("Vazamento no apartamento");
        goBack(false);
        waitText("Ver histórico de ocorrências");
        goBack(true);
        waitText("Imóvel Teste");
        main(() -> check(findDescription("Imóveis").isSelected(),
                "Voltar deve restaurar a aba Imóveis do proprietário"));
        passed++;

        api.singleProperty = false;
        checkPropertyHistory();
    }

    private void checkAppearance() throws Exception {
        android.content.SharedPreferences prefs = a.getSharedPreferences("acessibilidade", 0);
        try {
            main(() -> prefs.edit().remove("tamanhoTexto").putBoolean("fontes", true).apply());
            check(Ui.textSizeLevel(a) == 2, "A opção anterior de fontes maiores deve ser preservada");
            main(() -> prefs.edit().remove("fontes").apply());
            main(() -> a.admin.help());
            waitText("Tema escuro");
            main(() -> find("Ajustar texto e contraste").performClick());
            waitText("Padrão do Android");
            main(() -> {
                SeekBar slider = (SeekBar)findDescription("Tamanho do texto");
                float initial = ((TextView)find("Acompanhe seu imóvel")).getTextSize();
                slider.setProgress(1);
                check(find("Média") != null, "O controle deve ter a opção Média");
                float medium = ((TextView)find("Acompanhe seu imóvel")).getTextSize();
                slider.setProgress(2);
                check(find("Maior") != null, "O controle deve ter a opção Maior");
                check(initial < medium && medium < ((TextView)find("Acompanhe seu imóvel")).getTextSize(),
                        "A prévia deve aumentar em cada posição");
                TextView example = (TextView)find("Consulte o andamento dos seus pedidos de manutenção.");
                int regular = example.getCurrentTextColor();
                ((Switch)find("Alto contraste")).setChecked(true);
                check(regular != ((TextView)find("Consulte o andamento dos seus pedidos de manutenção.")).getCurrentTextColor(),
                        "O contraste deve mudar na prévia");
                check(Ui.textSizeLevel(a) == 0 && !prefs.getBoolean("contraste", false),
                        "A prévia não deve alterar as preferências");
            });
            capture("previa-clara.png");
            goBack(false);
            waitText("Ajustar texto e contraste");
            check(Ui.textSizeLevel(a) == 0 && !prefs.getBoolean("contraste", false), "Voltar deve descartar a prévia");
            main(() -> {
                check(backgroundColor() == Ui.PAPER, "O modo claro deve ser o padrão");
                ((Switch)find("Tema escuro")).setChecked(true);
            });
            waitText("Ajustar texto e contraste");
            main(() -> {
                check(Ui.darkMode(a) && backgroundColor() != Ui.PAPER, "Tema escuro deve redesenhar a tela");
                find("Ajustar texto e contraste").performClick();
            });
            waitText("Alto contraste");
            main(() -> {
                ((SeekBar)findDescription("Tamanho do texto")).setProgress(2);
                ((Switch)find("Alto contraste")).setChecked(true);
            });
            capture("previa-escura.png");
            main(() -> find("Aplicar alterações").performClick());
            waitText("Ajuda e acessibilidade");
            main(() -> {
                check(Ui.textSizeLevel(a) == 2, "O tema deve coexistir com fonte maior");
                check(prefs.getBoolean("contraste", false), "O tema deve coexistir com alto contraste");
                check(a.ui.textColor(Ui.NAVY) == android.graphics.Color.WHITE, "Alto contraste deve clarear o texto");
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    int light = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    int appearance = a.getWindow().getInsetsController().getSystemBarsAppearance();
                    check((appearance & light) == 0, "As barras escuras devem usar ícones claros");
                }
            });
            passed++;

            api.occurrenceExamples = true;
            main(() -> {a.role = "INQUILINO"; a.select("ocorrencias");});
            waitText("Buscar ocorrências");
            checkDarkField("Buscar ocorrências");
            waitShown("Nova ocorrência");
            main(() -> findDescription("Nova ocorrência").performClick());
            waitText("Imóvel de demonstração");
            checkDarkField("Descrição");
            capture("tema-escuro.png");
            passed++;

            main(() -> a.finish());
            waitForIdleSync();
            Intent intent = new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a = (MainActivity)startActivitySync(intent);
            waitText("Entrar na conta");
            checkDarkField("E-MAIL");
            main(() -> check(Ui.darkMode(a) && backgroundColor() == a.ui.paper() && Ui.textSizeLevel(a) == 2
                    && prefs.getBoolean("contraste", false), "As preferências devem persistir ao reabrir"));
            passed++;

            main(() -> {
                a.api = api;
                a.role = "ADMINISTRADOR";
                a.token = "teste-isolado";
                a.account = obj("{\"id\":1,\"nome\":\"Conta de Teste\"}");
                a.admin.help();
            });
            waitText("Tema escuro");
            main(() -> {
                ((Switch)find("Tema escuro")).setChecked(false);
                check(!Ui.darkMode(a) && backgroundColor() == Ui.PAPER, "Desativar deve restaurar o tema claro");
            });
            passed++;
        } finally {
            main(() -> prefs.edit().remove("temaEscuro").remove("fontes").remove("tamanhoTexto").remove("contraste").commit());
        }
    }

    private int backgroundColor() {
        ViewGroup window = a.findViewById(android.R.id.content);
        return ((android.graphics.drawable.ColorDrawable)window.getChildAt(0).getBackground()).getColor();
    }

    private void checkDarkField(String label) throws Exception {
        main(() -> {
            check(backgroundColor() == a.ui.paper() && Ui.darkMode(a), "A tela deve usar fundo escuro");
            EditText input = field(label);
            double text = android.graphics.Color.luminance(input.getCurrentTextColor());
            double surface = android.graphics.Color.luminance(a.ui.surface());
            check((text + 0.05) / (surface + 0.05) >= 4.5, "O texto do campo deve ter contraste");
        });
    }

    private void checkMaintenanceLive() throws Exception {
        NexoraApi local = new NexoraApi(18085);
        String senha = "TesteFicticio8!";
        main(() -> {
            a.api = local;
            find("Ainda não tem conta? Crie a sua agora").performClick();
            find("Inquilino").performClick();
        });
        preencherCadastroInquilino("11144477735", "NX-AAAAA-AAAAA");
        waitText("ID do imóvel não encontrado. Confira o código informado pela imobiliária.");
        iniciarSessaoLocal(local, "gestor-meu-imovel-ficticio@gmail.com", senha, "GESTOR", "imoveis");
        waitText("Apartamento ficticio QA");
        main(() -> findDescription("Apartamento ficticio QA. ").performClick());
        waitText("Vínculos do imóvel");
        main(() -> find("Vínculos do imóvel").performClick());
        waitText("Vínculos e histórico");
        waitText("Ativo");
        waitText("Ex-inquilino fictício");
        waitText("Inativo · vínculo encerrado");
        waitText("Motivo: Fim da locação fictícia");
        String antigo = local.login("ex-inquilino-nexora-ficticio@gmail.com", senha);
        check(local.listar("/api/v1/imoveis/meus", antigo).length() == 0,
            "O vínculo encerrado não deve expor o imóvel ao antigo inquilino");
        iniciarSessaoLocal(local, "admin-nexora-ficticio@gmail.com", senha, "ADMINISTRADOR", "usuarios");
        waitText("Cadastrar gestor e imobiliária");
        main(() -> find("Cadastrar gestor e imobiliária").performClick());
        waitText("Cadastrar gestor");
        String emailGestor = "gestor-horizonte-ficticio@gmail.com";
        main(() -> {
            field("Nome da imobiliária").setText("Imobiliária Horizonte QA");
            field("E-mail").setText(emailGestor);
            field("CNPJ da imobiliária").setText("55443322000105");
            field("Telefone com DDD").setText("34999990000");
            field("Senha inicial").setText(senha);
            find("Cadastrar gestor").performClick();
        });
        waitText("Cadastrar gestor e imobiliária");
        waitText("Imobiliária Horizonte QA");
        check("GESTOR".equals(local.perfil(local.login(emailGestor, senha)).getString("perfil")),
            "O gestor cadastrado pela administração deve conseguir entrar");
        waitText("Cadastrar proprietário");
        main(() -> find("Cadastrar proprietário").performClick());
        waitText("Novo proprietário");
        main(() -> {
            field("Nome completo ou razão social").setText("Gabriele Jordão");
            field("E-mail").setText("proprietario-cadastro-ficticio@gmail.com");
            field("Número do CPF ou CNPJ").setText("11144477735");
            field("Telefone com DDD").setText("34999990000");
            field("Senha inicial").setText(senha);
            find("Cadastrar proprietário").performClick();
        });
        waitText("Cadastrar gestor e imobiliária");
        waitText("Gabriele Jordão");
        iniciarSessaoLocal(local, "dono-meu-imovel-ficticio@gmail.com", senha, "PROPRIETARIO", "imoveis");
        waitText("Novo imóvel");
        main(() -> find("Novo imóvel").performClick());
        main(() -> {
            field("Identificação").setText("Imóvel do proprietário QA");
            field("Logradouro").setText("Rua fictícia QA");
            field("Número").setText("25");
            field("Cidade").setText("Uberaba");
            field("UF").setText("MG");
            field("CEP").setText("38010000");
            find("Salvar imóvel").performClick();
        });
        waitText("Imóvel do proprietário QA");
        waitShown("Imóvel do proprietário QA. ");
        iniciarSessaoLocal(local, "gestor-meu-imovel-ficticio@gmail.com", senha, "GESTOR", "ocorrencias");
        String reparo = "Reparo fictício revisado no emulador";
        String original = "Reparo ficticio no emulador";
        waitText(original);
        main(() -> findDescription(original + ". ").performClick());
        main(() -> find("Editar ocorrência").performClick());
        waitText("Salvar ocorrência");
        main(() -> {
            field("Descrição").setText(reparo);
            find("Salvar ocorrência").performClick();
        });
        waitText("Buscar ocorrências");
        waitText(reparo);
        main(() -> findDescription(reparo + ". ").performClick());
        main(() -> find("Pausar ocorrência").performClick());
        waitText("Pausada");
        main(() -> findDescription(reparo + ". ").performClick());
        main(() -> find("Retomar ocorrência").performClick());
        waitText("Em análise");
        main(() -> findDescription(reparo + ". ").performClick());
        waitText("Aprovar ocorrência");
        main(() -> find("Aprovar ocorrência").performClick());
        main(() -> {
            ((Spinner) findDescription("Quem arca com o custo do reparo?")).setSelection(1);
            find("Confirmar decisão").performClick();
        });
        waitText("Aprovada");
        passed++;

        String prazo = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
            .format(new java.util.Date(System.currentTimeMillis() + 5L * 86400000));
        main(() -> findDescription(reparo + ". ").performClick());
        main(() -> find("Solicitar orçamento").performClick());
        waitText("Encaminhar solicitação");
        main(() -> find("Encaminhar solicitação").performClick());
        waitText("Detalhe da ocorrência");
        iniciarSessaoLocal(local, "prestador-manutencao-ficticio@gmail.com", senha, "PRESTADOR", "inicio");
        waitText("Solicitações de orçamento");
        main(() -> findDescription("Solicitações de orçamento. ").performClick());
        waitText(reparo);
        main(() -> findDescription(reparo + ". ").performClick());
        waitText("Enviar orçamento");
        main(() -> {
            field("Valor (R$)").setText("250");
            field("Execução prevista").setText(prazo);
            field("Validade do orçamento").setText(prazo);
            find("Enviar orçamento").performClick();
        });
        waitText("Orçamento enviado");
        iniciarSessaoLocal(local, "gestor-meu-imovel-ficticio@gmail.com", senha, "GESTOR", "mais");
        main(() -> findDescription("Orçamentos. ").performClick());
        String valor = a.money("250");
        waitText(valor);
        long orcamento = local.listar("/api/v1/orcamentos", a.token).getJSONObject(0).getLong("id");
        main(() -> findDescription(valor + ". ").performClick());
        waitText("Aprovar orçamento");
        main(() -> find("Aprovar orçamento").performClick());
        tapDialogButton("Confirmar");
        waitText("Ordens de serviço");
        passed++;

        main(() -> a.select("mais"));
        main(() -> findDescription("Ordens de serviço. ").performClick());
        waitText("Nova ordem de serviço");
        main(() -> find("Nova ordem de serviço").performClick());
        main(() -> {
            field("Número do orçamento aprovado").setText(Long.toString(orcamento));
            field("Conclusão prevista").setText(prazo);
            find("Criar ordem").performClick();
        });
        waitText("Pendente");
        long ordem = local.listar("/api/v1/ordens-servico", a.token).getJSONObject(0).getLong("id");
        String numero = "Ordem nº " + ordem;
        iniciarSessaoLocal(local, "prestador-manutencao-ficticio@gmail.com", senha, "PRESTADOR", "kanban");
        waitText(numero);
        main(() -> findDescription(numero + ". ").performClick());
        waitText("Orçamento nº " + orcamento);
        main(() -> a.select("agenda"));
        waitText("Agenda");
        waitText(numero);
        main(() -> findDescription(numero + ". ").performClick());
        waitText("Agendar visita");
        main(() -> find("Agendar visita").performClick());
        main(() -> {
            field("Data da visita").setText(prazo);
            field("Horário da visita").setText("13:30");
            find("Salvar visita").performClick();
        });
        waitText("Visita: " + a.date(prazo) + " às 13:30\nConclusão prevista: " + a.date(prazo));
        main(() -> findDescription(numero + ". ").performClick());
        waitText("Remarcar visita");
        main(() -> find("Remarcar visita").performClick());
        main(() -> {
            field("Horário da visita").setText("15:30");
            find("Salvar visita").performClick();
        });
        waitText("Visita: " + a.date(prazo) + " às 15:30\nConclusão prevista: " + a.date(prazo));
        passed++;

        main(() -> a.select("kanban"));
        waitText(numero);
        main(() -> findDescription(numero + ". ").performClick());
        waitText("Iniciar execução");
        main(() -> find("Iniciar execução").performClick());
        waitText("Em execução");
        waitText("Minhas ordens");
        main(() -> findDescription(numero + ". ").performClick());
        waitText("Concluir serviço");
        main(() -> {
            field("Observações da execução").setText("Reparo fictício executado pelo prestador");
            find("Salvar observações").performClick();
        });
        waitText("Minhas ordens");
        waitText(numero);
        main(() -> findDescription(numero + ". ").performClick());
        waitText("Reparo fictício executado pelo prestador");
        main(() -> find("Concluir serviço").performClick());
        tapDialogButton("Concluir");
        waitText("Concluída");
        passed++;
        iniciarSessaoLocal(local, "gestor-meu-imovel-ficticio@gmail.com", senha, "GESTOR", "ocorrencias");
        waitText(reparo);
        main(() -> findDescription(reparo + ". ").performClick());
        waitText("Encerrar ocorrência");
        main(() -> find("Encerrar ocorrência").performClick());
        waitText("Encerrada");
        main(() -> findDescription(reparo + ". ").performClick());
        waitText("Situação atual: Encerrada.");
        passed++;

        iniciarSessaoLocal(local, "inquilino-meu-imovel-ficticio@gmail.com", senha, "INQUILINO", "ocorrencias");
        waitText(reparo);
        main(() -> findDescription(reparo + ". ").performClick());
        waitText("Situação atual: Encerrada.");
        String cancelar = "Ocorrência fictícia para cancelar";
        main(() -> a.select("ocorrencias"));
        waitShown("Nova ocorrência");
        main(() -> findDescription("Nova ocorrência").performClick());
        waitText("Apartamento ficticio QA");
        waitText("Escolher foto");
        waitText("Tirar foto");
        main(() -> {
            ((Spinner) findDescription("Prioridade")).setSelection(2);
            field("Descrição").setText(cancelar);
            find("Registrar ocorrência").performClick();
        });
        waitText("Buscar ocorrências");
        waitText(cancelar);
        main(() -> findDescription(cancelar + ". ").performClick());
        waitText("Prioridade: Alta");
        waitText("Ver fotos da ocorrência");
        iniciarSessaoLocal(local, "gestor-meu-imovel-ficticio@gmail.com", senha, "GESTOR", "ocorrencias");
        waitText(cancelar);
        main(() -> findDescription(cancelar + ". ").performClick());
        main(() -> find("Cancelar ocorrência").performClick());
        tapDialogButton("Confirmar");
        waitText("Cancelada");
    }

    private void preencherCadastroInquilino(String cpf, String codigo) throws Exception {
        waitText("Criar conta");
        main(() -> {
            field("Nome completo").setText("Gabriele Jordão");
            field("E-mail").setText("validacao-cadastro-ficticio@gmail.com");
            field("Telefone com DDD").setText("34999990000");
            field("CPF").setText(cpf);
            field("Senha").setText("TesteFicticio8!");
            field("ID do imóvel").setText(codigo);
            find("Criar conta").performClick();
        });
    }

    private void iniciarSessaoLocal(NexoraApi local, String email, String senha, String perfil, String aba) throws Exception {
        String sessao = local.login(email, senha);
        JSONObject conta = local.perfil(sessao);
        main(() -> {
            a.api = local;
            a.token = sessao;
            a.role = perfil;
            a.account = conta;
            a.select(aba);
        });
    }

    private void checkOccurrenceAnalysis() throws Exception {
        JSONObject item = new JSONObject("{\"id\":8,\"status\":\"ABERTA\",\"descricao\":\"Reparo fictício\"}");
        String custo = "Quem arca com o custo do reparo?";
        main(() -> {a.role = "GESTOR"; a.occurrenceDetail(item);});
        waitText("Aprovar ocorrência");
        main(() -> find("Aprovar ocorrência").performClick());
        waitShown(custo);
        main(() -> find("Confirmar decisão").performClick());
        waitText("Selecione quem arca com o custo do reparo.");
        main(() -> {
            ((Spinner) findDescription(custo)).setSelection(1);
            find("Confirmar decisão").performClick();
        });
        waitText("Últimas ocorrências");
        check(api.body.getBoolean("aprovada") && "PROPRIETARIO".equals(api.body.getString("responsavelPagamento")),
            "A aprovação deve enviar o responsável selecionado");
        main(() -> a.occurrenceDetail(item));
        waitText("Reprovar ocorrência");
        main(() -> find("Reprovar ocorrência").performClick());
        main(() -> {
            check(findDescription(custo) == null, "A reprovação não deve pedir o responsável");
            find("Confirmar decisão").performClick();
        });
        waitText("Últimas ocorrências");
        check(!api.body.getBoolean("aprovada") && !api.body.has("responsavelPagamento"),
            "A reprovação deve ser enviada sem responsável");
        for (String status : new String[]{"APROVADA", "PAUSADA", "CONCLUIDA"}) {
            item.put("status", status);
            main(() -> a.occurrenceDetail(item));
            waitText("Detalhe da ocorrência");
            main(() -> {
                boolean pausada = "PAUSADA".equals(status);
                check((find("Editar ocorrência") != null) == pausada, "A edição deve respeitar a situação");
                check((find("Retomar ocorrência") != null) == pausada, "A retomada só vale para ocorrência pausada");
                check((find("Cancelar ocorrência") != null) == pausada, "O cancelamento deve respeitar a situação");
                check((find("Encerrar ocorrência") != null) == "CONCLUIDA".equals(status),
                    "O encerramento deve continuar disponível apenas depois da conclusão");
            });
        }
    }

    private void checkProfileGuide() throws Exception {
        String[][] profiles = {{"ADMINISTRADOR", "Administrador", "Cadastro de usuários"},
                {"GESTOR", "Gestor", "Imóveis e participantes"}, {"INQUILINO", "Inquilino", "Meu imóvel"},
                {"PROPRIETARIO", "Proprietário", "Imóveis vinculados"}, {"PRESTADOR", "Prestador", "Categorias de serviço"}};
        for (String[] profile : profiles) {
            main(() -> {a.role = profile[0]; a.select("inicio");});
            waitShown("Abrir guia do seu perfil");
            main(() -> findDescription("Abrir guia do seu perfil").performClick());
            waitText("Orientações — " + profile[1]);
            waitText(profile[2]);
            goBack(true);
            waitShown("Abrir guia do seu perfil");
            passed++;
        }
        main(() -> findDescription("Abrir perfil").performClick());
        waitText("Ajuda e suporte");
        main(() -> findDescription("Ajuda e suporte. ").performClick());
        waitText("Contato oficial do Nexora");
        waitText("suporte@nexora.com\n(34) 3234-0000");
        waitText("O Nexora é um projeto acadêmico. Os contatos são ilustrativos e não oferecem atendimento.");
        waitText("Ajustar texto e contraste");
        main(() -> find("Guia do seu perfil").performClick());
        waitText("Orientações — Prestador");
        goBack(false);
        waitText("Ajustar texto e contraste");
        passed++;
    }

    private void checkSharedDesign() throws Exception {
        api.occurrenceExamples = true;
        api.demoAudit = true;
        String[][] profiles = {
                {"ADMINISTRADOR", "Marina", "Usuários", "Visão geral", "administrador"},
                {"GESTOR", "Rafael", "Imóveis", "Últimas ocorrências", "gestor"},
                {"INQUILINO", "Lucas", "Meu imóvel", "Últimas ocorrências", "inquilino"},
                {"PROPRIETARIO", "Helena", "Orçamentos", "Últimas ocorrências", "proprietario"},
                {"PRESTADOR", "Camila", "Agenda", "Solicitações de orçamento", "prestador"}
        };
        for (String[] profile : profiles) {
            main(() -> {
                a.role = profile[0];
                a.account = obj("{\"id\":1,\"nome\":\"" + profile[1] + " Demo\"}");
                a.select("inicio");
            });
            waitText("Olá, " + profile[1]);
            waitText(profile[3]);
            if ("ADMINISTRADOR".equals(profile[0])) waitText("Usuários ativos");
            main(() -> {
                View home = findDescription("Início");
                check(home != null && home.isSelected(), "Início deve indicar a aba ativa");
                check(findDescription(profile[2]) != null, "A navegação do perfil deve permanecer disponível");
                boolean podeAbrir = "INQUILINO".equals(profile[0])
                    || (a.usaApiDoSite() && "PROPRIETARIO".equals(profile[0]));
                check((findDescription("Nova ocorrência") != null) == podeAbrir,
                        "O acesso à abertura deve respeitar o perfil");
            });
            capture("identidade-" + profile[4] + ".png");
            passed++;
        }
    }

    private void checkAdminPanel() throws Exception {
        api.occurrenceExamples = true;
        api.demoAudit = true;
        main(() -> {a.account = obj("{\"id\":1,\"nome\":\"Marina Demo\"}"); a.select("inicio");});
        waitText("Olá, Marina");
        waitText("Visão geral");
        waitText("Usuários ativos");
        waitText("Ocorrências por situação");
        waitText("Últimas ocorrências");
        capture("painel-admin-demo.png");
        passed++;

        api.occurrenceExamples = false;
        api.emptyOccurrences = true;
        main(() -> a.select("inicio"));
        waitText("Nenhuma ocorrência cadastrada");
        main(() -> check(find("Ocorrências por situação") == null, "A tela vazia deve ter um único aviso"));
        passed++;
    }

    private void capture(String filename) throws Exception {
        java.util.concurrent.CountDownLatch frames = new java.util.concurrent.CountDownLatch(1);
        main(() -> a.getWindow().getDecorView().postOnAnimation(
                () -> a.getWindow().getDecorView().postOnAnimation(frames::countDown)));
        check(frames.await(3, java.util.concurrent.TimeUnit.SECONDS), "Painel não foi desenhado");
        waitForIdleSync();
        Thread.sleep(750);
        Bitmap screenshot = getUiAutomation().takeScreenshot();
        check(screenshot != null, "Captura do painel indisponível");
        try (FileOutputStream out = a.openFileOutput(filename, android.content.Context.MODE_PRIVATE)) {
            check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, out), "Não foi possível salvar a captura");
        } finally {
            screenshot.recycle();
        }
    }

    private void checkOrderDetail() throws Exception {
        api.orderExamples = true;
        main(() -> {a.role = "GESTOR"; a.select("mais");});
        waitText("Ordens de serviço");
        main(() -> findDescription("Ordens de serviço. ").performClick());
        waitText("Ordem nº 21");
        main(() -> findDescription("Ordem nº 21. ").performClick());
        waitText("Orçamento vinculado");
        waitText("Ocorrência nº 7");
        waitText("Prestador nº 4");
        waitText("Valor do orçamento: " + a.money("350"));
        passed++;
        goBack(true);
        waitText("Ordem nº 22");
        main(() -> findDescription("Ordem nº 22. ").performClick());
        waitText("Orçamento indisponível para consulta.");
        waitText("Orçamento nº 32");
        main(() -> check(find("Ocorrência nº 7") == null, "O detalhe não deve mostrar o orçamento da ordem anterior"));
        passed++;
        main(() -> {a.role = "PRESTADOR"; a.select("kanban");});
        waitText("Minhas ordens");
        waitText("Ordem nº 21");
        main(() -> {
            check(find("Nova ordem de serviço") == null, "O prestador só deve consultar as ordens");
            findDescription("Ordem nº 21. ").performClick();
        });
        waitText("Orçamento nº 31");
        main(() -> {
            check(find("Iniciar execução") != null && find("Concluir serviço") == null
                && find("Salvar observações") == null, "A ordem pendente deve permitir iniciar a execução");
        });
        goBack(true);
        waitText("Minhas ordens");
        passed++;
    }

    private void checkContractDetail() throws Exception {
        api.contractExamples = true;
        main(() -> {a.role = "GESTOR"; a.contracts();});
        waitText("Contrato CT-01");
        main(() -> findDescription("Contrato CT-01. ").performClick());
        waitText("Detalhe do contrato");
        waitText("Imóvel: Apartamento Azul · nº 8");
        waitText("Proprietário: Proprietário Teste · nº 2");
        waitText("Inquilino: Inquilino Teste · nº 3");
        waitText("Dia de vencimento: 10");
        passed++;
        goBack(true);
        waitText("Contrato CT-02");
        main(() -> findDescription("Contrato CT-02. ").performClick());
        waitText("Proprietário: Proprietário Teste · nº 2");
        waitText("Inquilino nº 99");
        passed++;
    }

    private void checkLinkPreview() throws Exception {
        api.linkExamples = true;
        main(() -> {a.role = "GESTOR"; a.admin.links();});
        waitText("Novo vínculo");
        main(() -> find("Novo vínculo").performClick());
        waitText("Apartamento Azul · nº 8");
        waitText("Rua das Flores, 120\nCidade Teste · SP");
        passed++;
        main(() -> ((Spinner)findDescription("Imóvel")).setSelection(1));
        waitText("Casa Verde · nº 9");
        waitText("Rua do Parque, 45\nCidade Teste · SP");
        passed++;
        main(() -> find("Criar vínculo").performClick());
        waitText("Novo vínculo");
        check("POST".equals(api.method) && api.body != null && api.body.getLong("imovelId") == 9,
                "O vínculo deve usar o imóvel da prévia");
        passed++;
    }

    private void checkPropertyHistory() throws Exception {
        api.historyExamples = true;
        main(() -> {a.role = "INQUILINO"; a.select("imovel");});
        waitText("Apartamento de teste");
        waitText("Casa de teste");
        main(() -> findDescription("Apartamento de teste. ").performClick());
        waitText("Ver histórico de ocorrências");
        main(() -> find("Ver histórico de ocorrências").performClick());
        waitText("Histórico de ocorrências");
        waitText("Vazamento no apartamento");
        main(() -> check(find("Pintura da casa") == null, "O histórico deve excluir o outro imóvel"));
        passed++;
        main(() -> findDescription("Vazamento no apartamento. ").performClick());
        waitText("Detalhe da ocorrência");
        goBack(false);
        waitText("Vazamento no apartamento");
        goBack(true);
        waitText("Ver histórico de ocorrências");
        goBack(true);
        waitText("Casa de teste");
        passed++;
        main(() -> findDescription("Casa de teste. ").performClick());
        waitText("Ver histórico de ocorrências");
        main(() -> find("Ver histórico de ocorrências").performClick());
        waitText("Pintura da casa");
        main(() -> check(find("Vazamento no apartamento") == null, "O segundo imóvel deve ter histórico próprio"));
        passed++;
    }

    private void checkOccurrenceScreens() throws Exception {
        api.occurrenceExamples = true;
        main(() -> {a.role = "INQUILINO"; a.select("inicio");});
        waitText("Últimas ocorrências");
        main(() -> {
            View plus = findDescription("Nova ocorrência");
            check(plus != null && plus.performClick(), "O botão de nova ocorrência deve abrir o formulário");
        });
        waitText("Imóvel de demonstração");
        waitText("Registrar ocorrência");
        main(() -> check(find("Registrar ocorrência").isEnabled(), "O vínculo deve habilitar o formulário"));
        goBack(true);
        waitText("Últimas ocorrências");
        passed++;

        main(() -> a.select("ocorrencias"));
        String[] filters = {"Abertas", "Em execução", "Concluídas", "Encerradas", "Pausadas", "Canceladas"};
        String[] examples = {"Vazamento na cozinha", "Tomada sem energia", "Pintura restaurada",
                "Chuveiro reparado", "Reparo da janela", "Pedido duplicado"};
        for (String example : examples) waitText(example);
        for (int i = 0; i < filters.length; i++) {
            final int selected = i;
            main(() -> find(filters[selected]).performClick());
            waitText(examples[i]);
            main(() -> {
                for (int j = 0; j < examples.length; j++) {
                    check((find(examples[j]) != null) == (j == selected), "Filtro incorreto: " + filters[selected]);
                }
            });
            passed++;
        }
        main(() -> {
            find("Todas").performClick();
            field("Buscar ocorrências").setText("janela");
        });
        waitText("Reparo da janela");
        main(() -> check(find("Pedido duplicado") == null, "A busca deve restringir a lista"));
        passed++;
    }

    private void checkOccurrenceAndAudit() throws Exception {
        api.demoAudit = true;
        waitText("Ver todas as ocorrências");
        main(() -> a.select("ocorrencias"));
        waitText("Ocorrência Teste");
        main(() -> {
            View occurrence = findDescription("Ocorrência Teste. ");
            check(occurrence != null && occurrence.getContentDescription().toString().contains("Nº 7"),
                    "A lista deve identificar a ocorrência 7");
            occurrence.performClick();
        });
        waitText("Detalhe da ocorrência");
        waitText("Imóvel nº 8");
        passed++;
        goBack(true);
        waitText("Ocorrência Teste");
        check(find("Detalhe da ocorrência") == null, "A seta deve voltar para a lista");
        passed++;

        main(() -> a.admin.audit());
        waitText("Histórico de auditoria");
        waitText("Registro 7");
        main(() -> {
            View entry = findDescription("CADASTRO. ");
            check(entry != null && entry.performClick(), "Registro de auditoria não abre");
        });
        waitText("Detalhe da auditoria");
        waitText("Identificador do log");
        waitText("101");
        waitText("Registro afetado");
        waitText("7");
        waitText("Ocorrencia");
        passed++;
        goBack(false);
        waitText("Histórico de auditoria");
        waitText("Registro 7");
        passed++;
    }

    private void checkNavigationAndDocuments() throws Exception {
        waitText("Ver todas as ocorrências");
        for (boolean header : new boolean[]{true, false}) {
            main(() -> a.admin.users());
            waitText("Proprietário Teste");
            main(() -> findDescription("Proprietário Teste.").performClick());
            waitText("Cadastro do usuário");
            main(() -> find("Editar usuário").performClick());
            waitText("Ver documentos mascarados");
            if (header) {
                main(() -> find("Ver documentos mascarados").performClick());
                String masked = "CPF: não disponível\nCNPJ: **.***.***/****-90";
                waitText(masked);
                main(() -> find("Ocultar documentos").performClick());
                check(find(masked) == null, "Ocultar documentos deve limpar o texto");
                passed++;
            }
            goBack(header);
            waitText("Cadastro do usuário");
            goBack(header);
            waitText("Cadastrar usuário");
            goBack(header);
            waitText("Ver todas as ocorrências");
            passed++;
        }
        main(() -> a.select("ocorrencias"));
        waitText("Ocorrência Teste");
        goBack(false);
        waitText("Ver todas as ocorrências");
        passed++;
    }

    private void goBack(boolean header) throws Exception {
        if (header) {
            main(() -> {
                View arrow = findDescription("Voltar");
                check(arrow != null && arrow.performClick(), "Seta Voltar indisponível");
            });
        } else {
            sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
        }
    }

    private void main(Runnable action) throws Exception {AtomicReference<Throwable> error=new AtomicReference<>();runOnMainSync(() -> {try{action.run();}catch(Throwable ex){error.set(ex);}});if(error.get()!=null)throw new Exception(error.get());}
    private void waitText(String text) throws Exception {for(int i=0;i<100;i++){waitForIdleSync();if(find(text)!=null)return;Thread.sleep(100);}throw new Exception("Tela não exibiu: "+text);}
    private void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private View find(String text){return find(a.getWindow().getDecorView(),text,false);}
    private View findDescription(String text){return find(a.getWindow().getDecorView(),text,true);}
    private View find(View view,String text,boolean description){
        if(description&&view.getContentDescription()!=null&&view.getContentDescription().toString().startsWith(text))return view;
        if(!description&&view instanceof TextView&&((TextView)view).getText().toString().equals(text))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),text,description);if(found!=null)return found;}}return null;
    }
    private EditText field(String label){return (EditText)findDescription(label);}
    private static JSONObject obj(String text){try{return new JSONObject(text);}catch(Exception e){throw new RuntimeException(e);}}
    static final class FakeApi extends NexoraApi {
        volatile JSONObject body;volatile String method;volatile int auditPages;
        volatile boolean demoAudit;
        volatile boolean occurrenceExamples;
        volatile boolean historyExamples;
        volatile boolean singleProperty;
        volatile boolean linkExamples;
        volatile boolean contractExamples;
        volatile boolean orderExamples;
        volatile boolean emptyOccurrences;
        volatile int notificationScenario;
        volatile boolean notificationRead;
        volatile boolean chartExamples;
        volatile boolean deactivationExample;
        volatile boolean userDocumentExamples;
        volatile boolean deactivated;
        volatile String changedPath;
        @Override JSONArray categoriasCadastro() throws Exception {
            return new JSONArray("[{\"id\":1,\"nome\":\"Hidráulica\",\"ativo\":true}]");
        }

        @Override JSONArray listar(String path,String token) throws Exception {
            if (userDocumentExamples && path.equals("/api/v1/usuarios")) {
                return new JSONArray("[{\"id\":1,\"nome\":\"Admin Demonstração\",\"perfil\":\"ADMINISTRADOR\","
                        + "\"ativo\":true,\"tipoPessoa\":null,\"documentoMascarado\":null},"
                        + "{\"id\":5,\"nome\":\"Prestadora Demonstrativa\",\"email\":\"prestadora@example.invalid\","
                        + "\"perfil\":\"PRESTADOR\",\"ativo\":true,\"tipoPessoa\":\"PJ\","
                        + "\"documentoMascarado\":\"**.***.***/****-95\"}]");
            }
            if (deactivationExample && path.equals("/api/v1/usuarios")) {
                return new JSONArray().put(obj("{\"id\":1,\"nome\":\"Admin Demonstração\",\"perfil\":\"ADMINISTRADOR\",\"ativo\":true}"))
                        .put(new JSONObject().put("id", 5).put("nome", "Gestor Demonstração")
                                .put("email", "gestor@example.invalid").put("perfil", "GESTOR")
                                .put("empresaId", 4).put("ativo", !deactivated).put("cpfMascarado", JSONObject.NULL)
                                .put("cnpjMascarado", "**.***.***/0001-**").put("senhaCadastrada", true));
            }
            if (path.equals("/api/v1/notificacoes") && notificationScenario != 0) {
                if (notificationScenario == 3)
                    throw new IllegalStateException("Notificações indisponíveis no ambiente de teste.");
                if (notificationScenario == 2) return new JSONArray();
                String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
                        .format(new java.util.Date());
                return new JSONArray()
                        .put(new JSONObject().put("id", 41).put("titulo", "Orçamento recebido")
                                .put("mensagem", "O orçamento de demonstração está disponível.")
                                .put("dataCriacao", today + "T09:00:00").put("lida", notificationRead))
                        .put(obj("{\"id\":42,\"titulo\":\"Serviço concluído\",\"mensagem\":\"Serviço de teste concluído.\","
                                + "\"dataCriacao\":\"2025-01-01T10:30:00Z\",\"lida\":true}"));
            }
            if (emptyOccurrences && path.equals("/api/v1/ocorrencias")) return new JSONArray();
            if (orderExamples && path.equals("/api/v1/ordens-servico"))
                return new JSONArray("[{\"id\":21,\"orcamentoId\":31,\"status\":\"PENDENTE\"},"
                        + "{\"id\":22,\"orcamentoId\":32,\"status\":\"PENDENTE\"}]");
            if (contractExamples && path.equals("/api/v1/contratos"))
                return new JSONArray().put(contract(1, "CT-01", 3)).put(contract(2, "CT-02", 99));
            if (contractExamples && path.equals("/api/v1/vinculos/participantes"))
                return new JSONArray("[{\"id\":2,\"nome\":\"Proprietário Teste\",\"perfil\":\"PROPRIETARIO\"},"
                        + "{\"id\":3,\"nome\":\"Inquilino Teste\",\"perfil\":\"INQUILINO\"}]");
            if (linkExamples && path.equals("/api/v1/vinculos/participantes"))
                return new JSONArray("[{\"id\":3,\"nome\":\"Inquilino Teste\",\"perfil\":\"INQUILINO\"}]");
            if (linkExamples && path.equals("/api/v1/imoveis"))
                return new JSONArray("[{\"id\":8,\"identificacao\":\"Apartamento Azul\",\"enderecoId\":81},"
                        + "{\"id\":9,\"identificacao\":\"Casa Verde\",\"enderecoId\":91}]");
            if (linkExamples && path.equals("/api/v1/enderecos"))
                return new JSONArray("[{\"id\":81,\"logradouro\":\"Rua das Flores\",\"numero\":\"120\",\"cidade\":\"Cidade Teste\",\"estado\":\"SP\"},"
                        + "{\"id\":91,\"logradouro\":\"Rua do Parque\",\"numero\":\"45\",\"cidade\":\"Cidade Teste\",\"estado\":\"SP\"}]");
            if (historyExamples && path.equals("/api/v1/imoveis/meus")) {
                JSONArray imoveis = new JSONArray("[{\"id\":8,\"identificacao\":\"Apartamento de teste\","
                    + "\"codigo\":\"NX-TESTE-00008\",\"statusVinculo\":\"ATIVO\",\"meuPapel\":\"INQUILINO\","
                    + "\"dataVinculo\":\"2026-01-01\",\"dataInicioContrato\":\"2026-01-15\"}]");
                if (!singleProperty) imoveis.put(new JSONObject("{\"id\":9,\"identificacao\":\"Casa de teste\","
                    + "\"codigo\":\"NX-TESTE-00009\",\"statusVinculo\":\"ATIVO\",\"meuPapel\":\"INQUILINO\"}"));
                return imoveis;
            }
            if (historyExamples && path.equals("/api/v1/ocorrencias")) {
                return new JSONArray().put(example(21, "Vazamento no apartamento", "PAUSADA"))
                        .put(example(22, "Pintura da casa", "ENCERRADA").put("imovelId", 9));
            }
            if(path.endsWith("usuarios"))return new JSONArray("[{\"id\":1,\"nome\":\"Conta de Teste\",\"perfil\":\"ADMINISTRADOR\",\"ativo\":true},{\"id\":2,\"nome\":\"Proprietário Teste\",\"perfil\":\"PROPRIETARIO\",\"ativo\":true,\"empresaId\":1},{\"id\":3,\"nome\":\"Inquilino Teste\",\"perfil\":\"INQUILINO\",\"ativo\":true}]");
            if(path.endsWith("empresas"))return new JSONArray("[{\"id\":1,\"razaoSocial\":\"Empresa Teste\",\"cnpj\":\"12345678000190\",\"ativo\":true}]");
            if(path.endsWith("imoveis"))return new JSONArray("[{\"id\":8,\"identificacao\":\"Imóvel Teste\"}]");
            if (occurrenceExamples && path.equals("/api/v1/vinculos/meus")) {
                return new JSONArray("[{\"imovelId\":8,\"identificacaoImovel\":\"Imóvel de demonstração\",\"status\":\"ATIVO\",\"papel\":\"INQUILINO\"}]");
            }
            if (occurrenceExamples && path.equals("/api/v1/imoveis/meus")) {
                return new JSONArray("[{\"id\":8,\"identificacao\":\"Imóvel de demonstração\",\"statusVinculo\":\"ATIVO\",\"meuPapel\":\"INQUILINO\"}]");
            }
            if (occurrenceExamples && path.endsWith("ocorrencias")) {
                return new JSONArray()
                        .put(example(7, "Vazamento na cozinha", "ABERTA"))
                        .put(example(8, "Tomada sem energia", "EM_EXECUCAO"))
                        .put(example(9, "Pintura restaurada", "CONCLUIDA"))
                        .put(example(10, "Chuveiro reparado", "ENCERRADA"))
                        .put(example(11, "Reparo da janela", "PAUSADA"))
                        .put(example(12, "Pedido duplicado", "CANCELADA"));
            }
            if(path.endsWith("ocorrencias"))return new JSONArray("[{\"id\":7,\"descricao\":\"Ocorrência Teste\",\"status\":\"ABERTA\",\"imovelId\":8}]");
            return new JSONArray();
        }
        private JSONObject contract(int id, String number, int tenantId) throws JSONException {
            return new JSONObject().put("id", id).put("numeroContrato", number).put("imovelId", 8)
                    .put("proprietarioId", 2).put("inquilinoId", tenantId).put("status", "ATIVO")
                    .put("valorAluguel", 1500).put("diaVencimento", 10)
                    .put("dataInicio", "2026-01-01").put("dataFim", "2026-12-31");
        }
        private JSONObject example(int id, String description, String state) throws JSONException {
            return new JSONObject().put("id", id).put("descricao", description)
                    .put("categoria", "Manutenção").put("status", state).put("imovelId", 8);
        }
        @Override JSONObject consultar(String path,String token) throws Exception {
            if (chartExamples && path.startsWith("/api/v1/auditoria?")) {
                return obj("{\"content\":[{\"id\":101,\"acao\":\"CADASTRO\",\"usuarioId\":1,"
                        + "\"entidadeAfetada\":\"Ocorrencia\",\"identificadorRegistroAfetado\":\"7\",\"dataHora\":\"2026-12-03T10:00:00\"},"
                        + "{\"id\":102,\"acao\":\"LOGIN\",\"usuarioId\":2,"
                        + "\"entidadeAfetada\":\"Seguranca\",\"identificadorRegistroAfetado\":\"8\",\"dataHora\":\"2026-11-03T10:00:00\"},"
                        + "{\"id\":103,\"acao\":\"CADASTRO\",\"usuarioId\":1,"
                        + "\"entidadeAfetada\":\"Imovel\",\"identificadorRegistroAfetado\":\"9\",\"dataHora\":\"2026-12-02T10:00:00\"}],"
                        + "\"last\":true,\"totalElements\":3}");
            }
            if (orderExamples && path.equals("/api/v1/orcamentos/31"))
                return obj("{\"id\":31,\"valor\":350,\"ocorrenciaId\":7,\"prestadorId\":4}");
            if (orderExamples && path.equals("/api/v1/orcamentos/32"))
                throw new IllegalStateException("Orçamento indisponível para consulta.");
            if (contractExamples && path.equals("/api/v1/imoveis/8"))
                return obj("{\"id\":8,\"identificacao\":\"Apartamento Azul\",\"enderecoId\":81}");
            if (path.equals("/api/v1/empresas/1")) return obj("{\"id\":1,\"cnpj\":\"12345678000190\"}");
            if (demoAudit && path.startsWith("/api/v1/auditoria?")) {
                return obj("{\"content\":[{\"id\":101,\"acao\":\"CADASTRO\",\"usuarioId\":1,"
                        + "\"entidadeAfetada\":\"Ocorrencia\",\"identificadorRegistroAfetado\":\"7\","
                        + "\"dataHora\":\"2026-12-03T10:00:00\"}],\"last\":true,\"totalElements\":1}");
            }
            if(path.contains("auditoria")){auditPages++;boolean second=path.contains("pagina=1");JSONArray rows=new JSONArray();int count=second?1:path.contains("tamanho=5")?5:100;
                for(int i=0;i<count;i++)rows.put(new JSONObject().put("id",second?101:i+1).put("acao","CADASTRO").put("usuarioId",1).put("entidadeAfetada","Contrato").put("identificadorRegistroAfetado","10").put("dataHora","2026-11-19T08:00:00"));
                return new JSONObject().put("content",rows).put("last",second).put("totalElements",101);}
            return new JSONObject().put("status","UP").put("aplicacao","NEXORA");
        }
        @Override void alterar(String path,String action,JSONObject payload,String token) throws Exception {
            if (deactivationExample && path.equals("/api/v1/usuarios/5") && action.equals("PUT")) {
                changedPath = path;
                deactivated = !payload.getBoolean("ativo");
            }
            if (notificationScenario == 1 && path.equals("/api/v1/notificacoes/41/lida") && action.equals("PATCH"))
                notificationRead = true;
            if(path.contains("auditoria"))throw new AssertionError("Não pode alterar logs");method=action;body=payload;
        }
    }
}
