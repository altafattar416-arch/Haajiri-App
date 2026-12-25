const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const USTAD_A = "ustad_alice_001";
const USTAD_B = "ustad_bob_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated users cannot read or write any Haajiri collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${USTAD_A}/students`).get());
  await assertFails(unauthDb.collection(`users/${USTAD_A}/attendance`).get());
  await assertFails(unauthDb.collection(`users/${USTAD_A}/holidays`).get());
  await assertFails(
    unauthDb.doc(`users/${USTAD_A}/students/st_1`).set({
      userId: USTAD_A,
      name: "Aarav",
      rollNumber: "101",
      className: "Class 10-A",
      avatarColorIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: classes, students (with photoThumb), attendance, and holidays CRUD succeed", async () => {
  const db = testEnv.authenticatedContext(USTAD_A).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // 1. Class create + list
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/classes/class_10a`).set({
      userId: USTAD_A,
      name: "Class 10-A",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(db.collection(`users/${USTAD_A}/classes`).get());

  // 2. Student create + partial update with photoThumb
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/students/stu_1`).set({
      userId: USTAD_A,
      name: "Aarav Sharma",
      rollNumber: "101",
      className: "Class 10-A",
      parentContact: "+91 98201 44510",
      avatarColorIndex: 2,
      photoThumb: "/9j/4AAQSkZJRgABAQAAAQABAAD",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/students/stu_1`).update({
      name: "Aarav S.",
      updatedAt: updated,
    })
  );
  await assertSucceeds(db.collection(`users/${USTAD_A}/students`).get());

  // 3. Attendance create + status update
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/attendance/2026-11-30_stu_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      dateIso: "2026-11-30",
      status: "PRESENT",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/attendance/2026-11-30_stu_1`).update({
      status: "LATE",
      updatedAt: updated,
    })
  );
  await assertSucceeds(db.collection(`users/${USTAD_A}/attendance`).get());

  // 4. Manual Ustad Holiday (Chutti) create + update + delete
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/holidays/2026-11-30`).set({
      userId: USTAD_A,
      dateIso: "2026-11-30",
      reason: "Ustad on travel",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/holidays/2026-11-30`).update({
      reason: "Personal leave",
      updatedAt: updated,
    })
  );
  await assertSucceeds(db.collection(`users/${USTAD_A}/holidays`).get());
  await assertSucceeds(db.doc(`users/${USTAD_A}/holidays/2026-11-30`).delete());
});

test("Cross-user isolation: Ustad B cannot read, list, write, or delete Ustad A data", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.doc(`users/${USTAD_A}/students/stu_1`).set({
      userId: USTAD_A,
      name: "Private Student",
      rollNumber: "101",
      className: "Class 10-A",
      parentContact: "+91 99999 00000",
      avatarColorIndex: 0,
      createdAt: created,
      updatedAt: created,
    });
    await adminDb.doc(`users/${USTAD_A}/holidays/2026-11-30`).set({
      userId: USTAD_A,
      dateIso: "2026-11-30",
      reason: "Leave",
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(USTAD_B).firestore();
  await assertFails(bobDb.collection(`users/${USTAD_A}/students`).get());
  await assertFails(bobDb.doc(`users/${USTAD_A}/students/stu_1`).get());
  await assertFails(bobDb.doc(`users/${USTAD_A}/students/stu_1`).update({ name: "Hacked", updatedAt: created }));
  await assertFails(bobDb.doc(`users/${USTAD_A}/students/stu_1`).delete());
  await assertFails(bobDb.doc(`users/${USTAD_A}/holidays/2026-11-30`).get());
});

test("Hardened schema validation blocks shadow fields, @DocumentId 'id', invalid status, immutable edits, and future timestamps", async () => {
  const db = testEnv.authenticatedContext(USTAD_A).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  // Reject ghost/shadow field (including `id`)
  await assertFails(
    db.doc(`users/${USTAD_A}/students/stu_bad_id`).set({
      id: "stu_bad_id",
      userId: USTAD_A,
      name: "Bad ID",
      rollNumber: "1",
      className: "A",
      avatarColorIndex: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.doc(`users/${USTAD_A}/classes/cls_future`).set({
      userId: USTAD_A,
      name: "Class Future",
      createdAt: future,
      updatedAt: future,
    })
  );

  // Reject invalid attendance status
  await assertFails(
    db.doc(`users/${USTAD_A}/attendance/2026-11-30_stu_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      dateIso: "2026-11-30",
      status: "EXCUSED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation on update
  await assertSucceeds(
    db.doc(`users/${USTAD_A}/students/stu_imm`).set({
      userId: USTAD_A,
      name: "Original",
      rollNumber: "10",
      className: "A",
      avatarColorIndex: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    db.doc(`users/${USTAD_A}/students/stu_imm`).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Fees, Remarks, Notices, and Multi-Session Attendance: owner CRUD succeeds and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(USTAD_A).firestore();
  const bobDb = testEnv.authenticatedContext(USTAD_B).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Multi-session attendance (Evening)
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/attendance/2026-12-07_EVENING_stu_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      dateIso: "2026-12-07",
      status: "PRESENT",
      session: "EVENING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Monthly Fee record create + update + cross-user deny
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/fees/2026-12_stu_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      monthKey: "2026-12",
      amount: 500,
      paidAmount: 500,
      status: "PAID",
      paidAtIso: "2026-12-07",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/fees/2026-12_stu_1`).update({
      amount: 600,
      paidAmount: 300,
      status: "PARTIAL",
      note: "Half paid",
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/fees`).get());
  await assertFails(bobDb.collection(`users/${USTAD_A}/fees`).get());

  // Student Remark / Test Marks create + cross-user deny
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/remarks/rem_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      dateIso: "2026-12-07",
      category: "TEST",
      title: "Weekly Recitation Test",
      scoreText: "19/20",
      comment: "Excellent pronunciation and discipline",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/remarks`).get());
  await assertFails(bobDb.doc(`users/${USTAD_A}/remarks/rem_1`).get());

  // Homework / Notice create + cross-user deny
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/notices/not_1`).set({
      userId: USTAD_A,
      dateIso: "2026-12-07",
      category: "HOMEWORK",
      className: "Class 10-A",
      title: "Today's Homework",
      message: "Revise Chapter 3 before tomorrow's class.",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/notices`).get());
  await assertFails(bobDb.collection(`users/${USTAD_A}/notices`).get());
});

test("Exams, Sabaq/Lessons, Approved Leave, and Student Archive: owner CRUD succeeds and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(USTAD_A).firestore();
  const bobDb = testEnv.authenticatedContext(USTAD_B).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Approved Leave status
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/attendance/2026-12-08_stu_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      dateIso: "2026-12-08",
      status: "LEAVE",
      note: "Approved family travel",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student Archive toggle
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/students/stu_arch`).set({
      userId: USTAD_A,
      name: "Zaid Khan",
      rollNumber: "12",
      className: "Class 5",
      avatarColorIndex: 1,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/students/stu_arch`).update({
      archived: true,
      className: "Class 6",
      updatedAt: updated,
    })
  );

  // Exam create + score update + cross-user deny
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/exams/exam_1`).set({
      userId: USTAD_A,
      title: "Monthly Test",
      subject: "Quran & Urdu",
      className: "Class 5",
      dateIso: "2026-12-08",
      maxMarks: 50,
      passMarks: 18,
      scores: { stu_1: 46, stu_2: 39 },
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/exams/exam_1`).update({
      scores: { stu_1: 48, stu_2: 41 },
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/exams`).get());
  await assertFails(bobDb.collection(`users/${USTAD_A}/exams`).get());

  // Sabaq / Lesson Progress create + update + cross-user deny
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/lessons/les_1`).set({
      userId: USTAD_A,
      studentId: "stu_1",
      dateIso: "2026-12-08",
      subject: "Quran / Nazra",
      currentLesson: "Para 5, Surah Al-Nisa, Page 84",
      status: "IN_PROGRESS",
      notes: "Good Tajweed",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/lessons/les_1`).update({
      status: "COMPLETED",
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/lessons`).get());
  await assertFails(bobDb.doc(`users/${USTAD_A}/lessons/les_1`).get());
});

test("Class Timetable and Ustad Daily Diary: owner CRUD succeeds and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(USTAD_A).firestore();
  const bobDb = testEnv.authenticatedContext(USTAD_B).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/timetable/tt_1`).set({
      userId: USTAD_A,
      dayOfWeek: 1,
      startTime: "08:00 AM",
      endTime: "08:45 AM",
      sortMinutes: 480,
      className: "Class 5",
      subject: "Quran Nazra",
      note: "Room 2",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/timetable/tt_1`).update({
      subject: "Quran Tajweed",
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/timetable`).get());
  await assertFails(bobDb.collection(`users/${USTAD_A}/timetable`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/diary/dia_1`).set({
      userId: USTAD_A,
      dateIso: "2026-12-08",
      className: "Class 5",
      subject: "Islamic Studies",
      taughtToday: "Completed Lesson 4 with examples",
      planTomorrow: "Start Lesson 5 revision",
      homework: "Memorize 5 lines",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${USTAD_A}/diary/dia_1`).update({
      homework: "Memorize 8 lines",
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${USTAD_A}/diary`).get());
  await assertFails(bobDb.doc(`users/${USTAD_A}/diary/dia_1`).get());
});



