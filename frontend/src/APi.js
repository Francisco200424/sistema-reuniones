import axios from 'axios';

const api = axios.create({
    baseURL: 'http://localhost:8181',
    withCredentials: true,
    headers: {
        'X-Requested-With': 'XMLHttpRequest'
    }
});

export default api;