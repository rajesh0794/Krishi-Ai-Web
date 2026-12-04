import api from './api';

const NURSERY_API = '/api/nursery';

export const getHomeFeed = (params = {}) =>
  api.get(`${NURSERY_API}/home`, { params });

export const executeSearch = (params = {}) =>
  api.get(`${NURSERY_API}/search`, { params });

export const getSuggestions = (params = {}) =>
  api.get(`${NURSERY_API}/suggestions`, { params });

export const getCategories = () =>
  api.get(`${NURSERY_API}/categories`);

export const getRecommendations = (params = {}) =>
  api.get(`${NURSERY_API}/recommendations`, { params });

export const getWishlist = (params = {}) =>
  api.get(`${NURSERY_API}/wishlist`, { params });

export const toggleWishlist = (data) =>
  api.post(`${NURSERY_API}/wishlist`, data);

export const getNurseryDetail = (id) =>
  api.get(`${NURSERY_API}/detail/${encodeURIComponent(id)}`);

export const getCropDetails = (id) =>
  api.get(`${NURSERY_API}/crops/${encodeURIComponent(id)}`);

export const getMapData = (params = {}) =>
  api.get(`${NURSERY_API}/map`, { params });

export const addReview = (data) =>
  api.post(`${NURSERY_API}/reviews`, data);

export const getOrders = () =>
  api.get(`${NURSERY_API}/orders`);

export const createOrder = (data) =>
  api.post(`${NURSERY_API}/orders`, data);
