const express = require('express');

const save = jest.fn();
jest.mock('../../config/firebase', () => {
  const firestore = jest.fn();
  firestore.FieldValue = { serverTimestamp: () => 'server-time' };
  return { firestore };
});
jest.mock('../../middleware/auth.middleware', () => (req, res, next) => {
  if (!req.headers.authorization) return res.status(401).json({ message: 'No token provided' });
  req.user = { uid: 'user-1' };
  return next();
});

const admin = require('../../config/firebase');
const feedback = require('./feedback.routes');
let server;
let base;

beforeAll(async () => {
  admin.firestore.mockReturnValue({ collection: () => ({ add: save }) });
  const app = express();
  app.use(express.json());
  app.use('/api/feedback', feedback);
  await new Promise((resolve) => { server = app.listen(0, '127.0.0.1', resolve); });
  base = `http://127.0.0.1:${server.address().port}/api/feedback`;
});
afterAll(() => new Promise((resolve) => server.close(resolve)));
beforeEach(() => { save.mockReset(); save.mockResolvedValue({ id: 'saved' }); });

const submit = (body, auth = true) => fetch(base, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', ...(auth ? { Authorization: 'Bearer test' } : {}) },
  body: JSON.stringify(body),
});

test('requires authentication and rejects invalid feedback', async () => {
  expect((await submit({ type: 'rating', rating: 5, message: '' }, false)).status).toBe(401);
  expect((await submit({ type: 'rating', rating: 6, message: '' })).status).toBe(400);
  expect((await submit({ type: 'bug', message: '  ' })).status).toBe(400);
  expect(save).not.toHaveBeenCalled();
});

test('stores authenticated bug reports and ratings', async () => {
  expect((await submit({ type: 'bug', message: '  Button fails  ', page: '/soil/quality' })).status).toBe(201);
  expect(save).toHaveBeenCalledWith(expect.objectContaining({ userId: 'user-1', type: 'bug', message: 'Button fails', rating: null, page: '/soil/quality' }));
  expect((await submit({ type: 'rating', rating: 4, message: '' })).status).toBe(201);
});

test('reports storage failure without claiming submission succeeded', async () => {
  save.mockRejectedValueOnce(new Error('database unavailable'));
  const log = jest.spyOn(console, 'error').mockImplementation(() => {});
  const response = await submit({ type: 'suggestion', message: 'Improve navigation' });
  expect(response.status).toBe(503);
  expect((await response.json()).message).toMatch(/could not be saved/i);
  log.mockRestore();
});
