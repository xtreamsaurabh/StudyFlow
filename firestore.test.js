const { test, describe, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";

let testEnv;

function validPastDate() {
  return new Date(Date.now() - 2000);
}

function futureDate() {
  return new Date(Date.now() + 60000);
}

describe("StudyFlow Firestore Security Rules", () => {
  before(async () => {
    const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host,
        port: Number(portStr),
        rules: fs.readFileSync("firestore.rules", "utf8"),
      },
    });
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  test("unauthenticated users are denied all reads and writes", async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.doc("users/alice").get());
    await assertFails(
      anonDb.doc("users/alice").set({
        userId: "alice",
        displayName: "Alice",
        educationLevel: "Secondary School",
        classOrCourse: "Class 10",
        board: "CBSE",
        dailyGoalMinutes: 180,
        language: "en",
        darkTheme: true,
        onboardingCompleted: true,
        createdAt: validPastDate(),
        updatedAt: validPastDate(),
      })
    );
    await assertFails(
      anonDb.collection("studyGroups").where("visibility", "==", "PUBLIC").get()
    );
  });

  test("user profile create, update, isolation, and anti-spoofing", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();

    const createdAt = validPastDate();
    const validProfile = {
      userId: "alice",
      displayName: "Aarav Sharma",
      educationLevel: "Senior Secondary",
      classOrCourse: "Class 12",
      board: "CBSE",
      stream: "Science PCM",
      degreeCourse: "",
      semester: "",
      targetExams: ["JEE Main", "JEE Advanced"],
      targetExamYear: "2027",
      dailyGoalMinutes: 240,
      language: "en",
      studySchedule: "Morning Focus",
      weakSubjects: ["Chemistry"],
      strongSubjects: ["Physics"],
      darkTheme: true,
      notificationsEnabled: true,
      aiDataPermission: false,
      pomodoroWorkMinutes: 25,
      pomodoroBreakMinutes: 5,
      onboardingCompleted: true,
      publicProfileEnabled: false,
      createdAt,
      updatedAt: createdAt,
    };

    // Valid owner create
    await assertSucceeds(aliceDb.doc("users/alice").set(validProfile));

    // Owner read succeeds; listing /users is denied; Bob cannot read Alice
    await assertSucceeds(aliceDb.doc("users/alice").get());
    await assertFails(aliceDb.collection("users").get());
    await assertFails(bobDb.doc("users/alice").get());

    // Reject ghost/shadow field on create
    await assertFails(
      bobDb.doc("users/bob").set({
        ...validProfile,
        userId: "bob",
        id: "bob",
      })
    );

    // Reject future timestamp
    await assertFails(
      bobDb.doc("users/bob").set({
        ...validProfile,
        userId: "bob",
        createdAt: futureDate(),
      })
    );

    // Valid partial update by owner
    await assertSucceeds(
      aliceDb.doc("users/alice").update({
        dailyGoalMinutes: 300,
        language: "hi",
        updatedAt: validPastDate(),
      })
    );

    // Reject immutable createdAt modification
    await assertFails(
      aliceDb.doc("users/alice").update({
        createdAt: new Date(Date.now() - 10000),
        updatedAt: validPastDate(),
      })
    );

    // Reject Bob updating Alice
    await assertFails(
      bobDb.doc("users/alice").update({
        dailyGoalMinutes: 120,
        updatedAt: validPastDate(),
      })
    );
  });

  test("private user subcollections (subjects, chapters, sessions, tasks, timetable, notes, exams, quizzes)", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const now = validPastDate();

    // Subject create & isolation
    await assertSucceeds(
      aliceDb.doc("users/alice/subjects/sub_001").set({
        userId: "alice",
        name: "Physics",
        examTag: "CBSE Class 12",
        colorHex: "#70F05D",
        targetHours: 60,
        customSubject: false,
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(aliceDb.collection("users/alice/subjects").get());
    await assertFails(bobDb.doc("users/alice/subjects/sub_001").get());
    await assertFails(bobDb.collection("users/alice/subjects").get());

    // Chapter create & update
    await assertSucceeds(
      aliceDb.doc("users/alice/chapters/chp_001").set({
        userId: "alice",
        subjectId: "sub_001",
        examTag: "CBSE Class 12",
        title: "Electrostatics",
        syllabusSource: "Starter Template",
        academicYear: "2026-27",
        status: "IN_PROGRESS",
        completionPercent: 40,
        practiceCount: 10,
        revisionCount: 1,
        notesSummary: "Gauss law",
        topics: ["Coulomb Law", "Gauss Law"],
        createdAt: now,
        updatedAt: now,
      })
    );

    // Session create
    await assertSucceeds(
      aliceDb.doc("users/alice/sessions/ses_001").set({
        userId: "alice",
        subjectId: "sub_001",
        subjectName: "Physics",
        chapterName: "Electrostatics",
        topicName: "Gauss Law",
        studyMode: "Self Study",
        startTimeMillis: 1700000000000,
        endTimeMillis: 1700003600000,
        durationSeconds: 3600,
        pausedSeconds: 120,
        goalMinutes: 60,
        dateKey: "2026-12-13",
        manualEntry: false,
        pomodoroCount: 2,
        notes: "Completed 15 numericals",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Task create & toggle completed
    await assertSucceeds(
      aliceDb.doc("users/alice/tasks/tsk_001").set({
        userId: "alice",
        title: "Solve NCERT Exercise 2.1",
        description: "All questions",
        taskType: "Homework",
        subjectId: "sub_001",
        subjectName: "Physics",
        examTag: "CBSE Class 12",
        priority: "HIGH",
        dueDateMillis: 1700086400000,
        completed: false,
        reminderEnabled: true,
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      aliceDb.doc("users/alice/tasks/tsk_001").update({
        completed: true,
        updatedAt: validPastDate(),
      })
    );

    // Timetable slot create
    await assertSucceeds(
      aliceDb.doc("users/alice/timetable/slt_001").set({
        userId: "alice",
        title: "Morning Physics Block",
        slotType: "STUDY",
        subjectName: "Physics",
        examTag: "CBSE Class 12",
        dayOfWeek: 1,
        startMinuteOfDay: 360,
        endMinuteOfDay: 450,
        repeatWeekly: true,
        reminderEnabled: true,
        colorHex: "#70F05D",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Note create
    await assertSucceeds(
      aliceDb.doc("users/alice/notes/not_001").set({
        userId: "alice",
        title: "Gauss Law Formula",
        content: "Flux = Q_enclosed / epsilon_0",
        subjectName: "Physics",
        chapterName: "Electrostatics",
        noteType: "FORMULA",
        tags: ["electrostatics", "important"],
        pinned: true,
        imageUri: "",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Exam goal create
    await assertSucceeds(
      aliceDb.doc("users/alice/exams/exm_001").set({
        userId: "alice",
        examName: "JEE Main",
        targetYear: "2027",
        syllabusSource: "Configurable",
        academicYear: "2026-27",
        subjects: ["Physics", "Chemistry", "Mathematics"],
        mockTestsTaken: 2,
        avgMockScore: 78,
        pyqSolved: 45,
        pyqTotal: 200,
        customExam: false,
        createdAt: now,
        updatedAt: now,
      })
    );

    // Quiz attempt create (append-only, update denied)
    await assertSucceeds(
      aliceDb.doc("users/alice/quizzes/quz_001").set({
        userId: "alice",
        title: "Gauss Law Quiz",
        subjectName: "Physics",
        chapterName: "Electrostatics",
        topicName: "Gauss Law",
        totalQuestions: 5,
        correctAnswers: 4,
        incorrectAnswers: 1,
        accuracyPercent: 80,
        timeTakenSeconds: 240,
        aiGenerated: true,
        createdAt: now,
      })
    );
    await assertFails(
      aliceDb.doc("users/alice/quizzes/quz_001").update({
        correctAnswers: 5,
      })
    );
  });

  test("study groups lifecycle: public & private visibility, invite code, join/leave, check-in, and moderated chat", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const charlieDb = testEnv.authenticatedContext("charlie").firestore();
    const now = validPastDate();

    // Alice creates a PRIVATE study group
    await assertSucceeds(
      aliceDb.doc("studyGroups/grp_priv1").set({
        name: "Class 10 Board Warriors",
        description: "Daily 3-hour study accountability",
        creatorId: "alice",
        educationLevel: "Secondary School",
        classOrBoard: "CBSE Class 10",
        subjectTag: "Mathematics",
        examTag: "CBSE Class 10",
        inviteCode: "ABC123",
        visibility: "PRIVATE",
        dailyTargetMinutes: 180,
        memberUids: ["alice"],
        memberCount: 1,
        announcement: "Welcome!",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Alice also creates a PUBLIC study group
    await assertSucceeds(
      aliceDb.doc("studyGroups/grp_pub1").set({
        name: "NEET Bio Revision Club",
        description: "NCERT Biology daily chapter check-ins",
        creatorId: "alice",
        educationLevel: "Competitive Exam Preparation",
        classOrBoard: "NEET UG",
        subjectTag: "Biology",
        examTag: "NEET UG",
        inviteCode: "PUB999",
        visibility: "PUBLIC",
        dailyTargetMinutes: 150,
        memberUids: ["alice"],
        memberCount: 1,
        announcement: "Daily 7 PM quiz",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Public groups list query succeeds for any signed-in user
    await assertSucceeds(
      charlieDb.collection("studyGroups").where("visibility", "==", "PUBLIC").get()
    );

    // Register invite code (direct get allowed, list denied)
    await assertSucceeds(
      aliceDb.doc("groupInvites/ABC123").set({
        groupId: "grp_priv1",
        groupName: "Class 10 Board Warriors",
        creatorId: "alice",
        createdAt: now,
      })
    );
    await assertSucceeds(bobDb.doc("groupInvites/ABC123").get());
    await assertFails(bobDb.collection("groupInvites").get());

    // Charlie (non-member) cannot read private group
    await assertFails(charlieDb.doc("studyGroups/grp_priv1").get());

    // Alice adds herself as CREATOR member
    await assertSucceeds(
      aliceDb.doc("studyGroups/grp_priv1/members/alice").set({
        groupId: "grp_priv1",
        userId: "alice",
        displayName: "Alice",
        groupVisibility: "PRIVATE",
        memberUids: ["alice"],
        todayMinutes: 60,
        totalMinutes: 600,
        attendanceDays: 3,
        lastCheckInDate: "2026-12-13",
        role: "CREATOR",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Bob joins grp_priv1 by adding only his own UID
    await assertSucceeds(
      bobDb.doc("studyGroups/grp_priv1").update({
        memberUids: ["alice", "bob"],
        memberCount: 2,
        updatedAt: validPastDate(),
      })
    );

    // Bob creates his member profile
    await assertSucceeds(
      bobDb.doc("studyGroups/grp_priv1/members/bob").set({
        groupId: "grp_priv1",
        userId: "bob",
        displayName: "Bob",
        groupVisibility: "PRIVATE",
        memberUids: ["alice", "bob"],
        todayMinutes: 45,
        totalMinutes: 120,
        attendanceDays: 1,
        lastCheckInDate: "2026-12-13",
        role: "MEMBER",
        createdAt: now,
        updatedAt: now,
      })
    );

    // Bob lists private group members with array-contains query
    await assertSucceeds(
      bobDb
        .collection("studyGroups/grp_priv1/members")
        .where("memberUids", "array-contains", "bob")
        .get()
    );

    // Bob cannot update group announcement (creator only)
    await assertFails(
      bobDb.doc("studyGroups/grp_priv1").update({
        announcement: "Hacked!",
        updatedAt: validPastDate(),
      })
    );

    // Alice (creator) CAN update announcement
    await assertSucceeds(
      aliceDb.doc("studyGroups/grp_priv1").update({
        announcement: "Mock test Sunday 10 AM!",
        updatedAt: validPastDate(),
      })
    );

    // Alice posts a message, Bob flags it
    await assertSucceeds(
      aliceDb.doc("studyGroups/grp_priv1/messages/msg_001").set({
        groupId: "grp_priv1",
        senderId: "alice",
        senderName: "Alice",
        groupVisibility: "PRIVATE",
        memberUids: ["alice", "bob"],
        text: "Finished trigonometry chapter today!",
        flagged: false,
        createdAt: now,
      })
    );

    await assertSucceeds(
      bobDb.doc("studyGroups/grp_priv1/messages/msg_001").update({
        flagged: true,
      })
    );

    // Bob cannot edit Alice's message text
    await assertFails(
      bobDb.doc("studyGroups/grp_priv1/messages/msg_001").update({
        text: "Modified text",
        flagged: true,
      })
    );

    // Bob leaves group
    await assertSucceeds(
      bobDb.doc("studyGroups/grp_priv1").update({
        memberUids: ["alice"],
        memberCount: 1,
        updatedAt: validPastDate(),
      })
    );
    await assertSucceeds(bobDb.doc("studyGroups/grp_priv1/members/bob").delete());
  });
});
