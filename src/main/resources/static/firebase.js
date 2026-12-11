import { initializeApp } from "https://gstatic.com";
import { getAuth, createUserWithEmailAndPassword, signInWithEmailAndPassword, onAuthStateChanged, signOut } from "https://gstatic.com";
import { getFirestore, doc, setDoc, collection, getDocs } from "https://gstatic.com";

// For Firebase JS SDK v7.20.0 and later, measurementId is optional
const firebaseConfig = {
  apiKey: "AIzaSyDdUBS45j4M7TxZjLhvQiM_3HpWQlytmOk",
  authDomain: "roommate-finder-c4c4f.firebaseapp.com",
  projectId: "roommate-finder-c4c4f",
  storageBucket: "roommate-finder-c4c4f.firebasestorage.app",
  messagingSenderId: "816921708905",
  appId: "1:816921708905:web:d3618bbe1c0190d35fd5f8",
  measurementId: "G-CE2DGMDF6B"
};
const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

export async function registerStudent(firstName, lastName, email, password) {
    if (!email.toLowerCase().endsWith("@csusm.edu")) {
        throw new Error("Please use a valid @csusm.edu email.");
    }
    const cred = await createUserWithEmailAndPassword(auth, email, password);
    await setDoc(doc(db, "UserProfile", cred.user.uid), {
        uid: cred.user.uid,
        email: email.toLowerCase(),
        firstName,
        lastName,
        name: `${firstName} ${lastName}`.trim()
    });
    return cred.user;
}

export async function loginStudent(email, password) {
    const cred = await signInWithEmailAndPassword(auth, email, password);
    return cred.user;
}

export async function saveStudentProfile(profileData) {
    const user = auth.currentUser;
    if (!user) throw new Error("You must be logged in first.");
    await setDoc(doc(db, "UserProfile", user.uid), {
        ...profileData,
        uid: user.uid,
        email: user.email,
        updatedAt: new Date().toISOString()
    }, { merge: true });
}

// 4. Load all profiles for the Main Feed
export async function getAllProfiles() {
    const snapshot = await getDocs(collection(db, "UserProfile"));
    return snapshot.docs.map(d => ({ id: d.id, ...d.data() }));
}

export { auth, db, onAuthStateChanged, signOut };

