const express = require('express');
const admin = require('../../config/firebase');
const verifyToken = require('../../middleware/auth.middleware');

const router = express.Router();
const TYPES = new Set(['rating', 'suggestion', 'bug']);

router.post('/', verifyToken, async (req, res) => {
  const { type, rating, message, page } = req.body || {};
  if (!TYPES.has(type)) return res.status(400).json({ message: 'Choose a valid feedback type.' });
  if (type === 'rating' && (!Number.isInteger(rating) || rating < 1 || rating > 5)) {
    return res.status(400).json({ message: 'Select a rating from 1 to 5.' });
  }
  if (typeof message !== 'string' || message.length > 2000 || (type !== 'rating' && !message.trim())) {
    return res.status(400).json({ message: 'Enter a description of up to 2,000 characters.' });
  }
  if (page !== undefined && (typeof page !== 'string' || page.length > 500 || !page.startsWith('/') || page.startsWith('//'))) {
    return res.status(400).json({ message: 'Invalid page path.' });
  }

  try {
    await admin.firestore().collection('platformFeedback').add({
      userId: req.user.uid,
      type,
      rating: type === 'rating' ? rating : null,
      message: message.trim(),
      page: page || '/',
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return res.status(201).json({ message: 'Thank you for your feedback.' });
  } catch (error) {
    console.error('Feedback save failed:', error.message);
    return res.status(503).json({ message: 'Feedback could not be saved. Please try again later.' });
  }
});

module.exports = router;
