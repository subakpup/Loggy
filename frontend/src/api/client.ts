import axios from 'axios';

const API_BASE_URL = '/api/v1'; // Proxy uses /api/v1

export const client = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    },
});
// Request interceptor to add auth token
client.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('accessToken');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => {
        return Promise.reject(error);
    }
);

// Response interceptor for consistent error handling
// Response interceptor for consistent error handling wrapper
client.interceptors.response.use(
    (response) => response.data,
    async (error) => {
        const originalRequest = error.config;

        // Handle 401: Unauthorized (Token Expired)
        if (error.response?.status === 401 && !originalRequest._retry) {
            originalRequest._retry = true;
            const refreshToken = localStorage.getItem('refreshToken');

            if (refreshToken) {
                try {
                    // Call refresh endpoint directly
                    const { data } = await axios.post(`${API_BASE_URL}/auth/refresh`, {
                        refreshToken: refreshToken
                    });

                    // Backend returns ApiResponseDto<RefreshTokenResponseDto> with 'data' field
                    // RefreshTokenResponseDto only contains accessToken
                    const newAccessToken = data.data.accessToken;

                    if (newAccessToken) {
                        localStorage.setItem('accessToken', newAccessToken);
                        // refreshToken is not returned by backend, keep existing one

                        // Update authorization header and retry original request
                        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;

                        // We need to route the retry through 'client' to strip the data again? 
                        // Or just axios? If we use axios(originalRequest), it won't have the response interceptor stripping 'data' envelope.
                        // But original caller expects the stripped data.
                        // Let's use client(originalRequest) but be careful not to loop.
                        // Actually better to use axios(originalRequest) and manually strip if needed, 
                        // OR just return client(originalRequest) which will trigger interceptor again (but _retry=true so no loop on 401).
                        return client(originalRequest);
                    }
                } catch (refreshError) {
                    // Refresh failed (expired or invalid)
                    console.error("Token refresh failed:", refreshError);
                    localStorage.removeItem('accessToken');
                    localStorage.removeItem('refreshToken');
                    window.location.href = '/login'; // Force redirect
                    return Promise.reject(refreshError);
                }
            } else {
                // No refresh token available, just logout
                localStorage.removeItem('accessToken');
                localStorage.removeItem('refreshToken');
                // window.location.href = '/login'; // Optional: Let the page handle it or force here
            }
        }
        return Promise.reject(error);
    }
);
