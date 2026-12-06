import { addDoc, collection, getDocs, limit, orderBy, query, serverTimestamp } from 'firebase/firestore';
import { db } from './firebase';

export function saveCropRecommendation(uid, prediction, inputs, confidence) {
  return addDoc(collection(db, 'users', uid, 'cropRecommendations'), {
    prediction, inputs, confidence, createdAt: serverTimestamp(),
  });
}

export async function getRecentCropRecommendations(uid) {
  const snapshot = await getDocs(query(collection(db, 'users', uid, 'cropRecommendations'), orderBy('createdAt', 'desc'), limit(5)));
  return snapshot.docs.map(item => ({ id: item.id, ...item.data() }));
}
