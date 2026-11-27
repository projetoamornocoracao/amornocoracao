const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const SAMPLE_IMAGE_B64 = "/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAAgGBgcGBQgHBwcJCQgK";

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write pedidos", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pedidos").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-1001",
      categoria: "CADEIRA_RODAS",
      nomeCompleto: "Maria Silva",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua das Flores, 120 - Centro",
      telefone: "(11) 99999-1234",
      pesoKg: 68.5,
      fotoDocumentoBase64: SAMPLE_IMAGE_B64,
      fotoDocumentoLabel: "RG (Frente)",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create valid requests for all 4 NGO category profiles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const pedidosRef = aliceDb.collection("users").doc(ALICE_UID).collection("pedidos");
  const now = new Date(Date.now() - 2000);

  // 1. Mobilidade / Leito (Cadeira de Rodas)
  await assertSucceeds(
    pedidosRef.doc("ped_cadeira").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-1001",
      categoria: "CADEIRA_RODAS",
      nomeCompleto: "José Carlos Oliveira",
      status: "EM_ANALISE",
      enderecoCompleto: "Av. Brasil, 450, Ap 12 - São Paulo/SP",
      telefone: "(11) 98765-4321",
      pesoKg: 74.0,
      fotoDocumentoBase64: SAMPLE_IMAGE_B64,
      fotoDocumentoLabel: "RG (Frente)",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Prótese de perna sob medida
  await assertSucceeds(
    pedidosRef.doc("ped_protese").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-1002",
      categoria: "PROTESE_PERNA",
      nomeCompleto: "Antônio Marcos Souza",
      status: "EM_ANALISE",
      telefone: "(21) 99888-7766",
      tempoAmputacao: "1 ano e 4 meses",
      detalheProtese: "Transtibial direita",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Fraldas geriátricas
  await assertSucceeds(
    pedidosRef.doc("ped_fralda").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-1003",
      categoria: "FRALDAS_GERIATRICAS",
      nomeCompleto: "Dona Tereza Almeida",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua Esperança, 88 - Belo Horizonte/MG",
      telefone: "(31) 97777-1122",
      tamanhoFralda: "G",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Medicações
  await assertSucceeds(
    pedidosRef.doc("ped_med").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-1004",
      categoria: "MEDICACOES",
      nomeCompleto: "Cláudia Ferreira",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua da Paz, 310 - Curitiba/PR",
      nomeMedicacao: "Insulina Glargina",
      fotoDocumentoBase64: SAMPLE_IMAGE_B64,
      fotoDocumentoLabel: "Receita Médica Atualizada",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Rejects missing category-specific fields, ghost keys, @DocumentId id key, and pre-approved status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const pedidosRef = aliceDb.collection("users").doc(ALICE_UID).collection("pedidos");
  const now = new Date(Date.now() - 2000);

  // Missing pesoKg on CAMA_HOSPITALAR
  await assertFails(
    pedidosRef.doc("bad_bed").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-2001",
      categoria: "CAMA_HOSPITALAR",
      nomeCompleto: "Pedro Henrique",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua A, 10 - Centro",
      telefone: "(11) 91111-2222",
      fotoDocumentoBase64: SAMPLE_IMAGE_B64,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Missing tempoAmputacao on PROTESE_PERNA
  await assertFails(
    pedidosRef.doc("bad_protese").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-2002",
      categoria: "PROTESE_PERNA",
      nomeCompleto: "Pedro Henrique",
      status: "EM_ANALISE",
      telefone: "(11) 91111-2222",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid tamanhoFralda on FRALDAS_GERIATRICAS
  await assertFails(
    pedidosRef.doc("bad_fralda").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-2003",
      categoria: "FRALDAS_GERIATRICAS",
      nomeCompleto: "Pedro Henrique",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua A, 10 - Centro",
      telefone: "(11) 91111-2222",
      tamanhoFralda: "GIGANTE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Missing fotoDocumentoBase64 on MEDICACOES
  await assertFails(
    pedidosRef.doc("bad_med").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-2004",
      categoria: "MEDICACOES",
      nomeCompleto: "Pedro Henrique",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua A, 10 - Centro",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pre-approved status spoof
  await assertFails(
    pedidosRef.doc("bad_status").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-2005",
      categoria: "FRALDAS_GERIATRICAS",
      nomeCompleto: "Pedro Henrique",
      status: "APROVADO",
      enderecoCompleto: "Rua A, 10 - Centro",
      telefone: "(11) 91111-2222",
      tamanhoFralda: "M",
      createdAt: now,
      updatedAt: now,
    })
  );

  // @DocumentId `id` field injected or ghost field
  await assertFails(
    pedidosRef.doc("bad_id").set({
      id: "bad_id",
      userId: ALICE_UID,
      protocolo: "AMC-2026-2006",
      categoria: "FRALDAS_GERIATRICAS",
      nomeCompleto: "Pedro Henrique",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua A, 10 - Centro",
      telefone: "(11) 91111-2222",
      tamanhoFralda: "M",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp
  await assertFails(
    pedidosRef.doc("bad_time").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-2007",
      categoria: "FRALDAS_GERIATRICAS",
      nomeCompleto: "Pedro Henrique",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua A, 10 - Centro",
      telefone: "(11) 91111-2222",
      tamanhoFralda: "M",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Partial update, cancel, terminal state lock, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").set({
      userId: ALICE_UID,
      protocolo: "AMC-2026-3001",
      categoria: "MULETAS",
      nomeCompleto: "Ana Paula Santos",
      status: "EM_ANALISE",
      enderecoCompleto: "Rua Sete, 50 - Salvador/BA",
      telefone: "(71) 98888-0000",
      pesoKg: 62.0,
      fotoDocumentoBase64: SAMPLE_IMAGE_B64,
      fotoDocumentoLabel: "RG (Frente)",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update while EM_ANALISE
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").update({
      telefone: "(71) 99999-1111",
      observacoes: "Portão azul próximo à praça",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable field mutation (createdAt or categoria)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").update({
      categoria: "ANDADOR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation: Bob cannot read, list, update, or delete Alice's pedido
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pedidos").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").update({
      telefone: "000000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").delete());

  // Cancel action succeeds, then terminal state locks further updates
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").update({
      status: "CANCELADO",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").doc("ped_1").update({
      telefone: "(71) 91234-5678",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Owner list query aligned with repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pedidos").orderBy("createdAt", "desc").get()
  );
});
