import { client } from './client';

// DTO Interfaces
export interface LoginRequestDto {
    email: string;
    password: string;
}

export interface LoginResponseDto {
    accessToken: string;
    refreshToken: string;
    user: {
        id: number;
        displayName: string;
        status: string;  // ONLINE | OFFLINE | MEETING | EMPTY
    };
}

export interface SignupRequestDto {
    email: string;
    password: string;
    displayName: string;
}

export interface SignupResponseDto {
    userId: number;
    email: string;
    displayName: string;
}

export interface EmailCheckResponseDto {
    available: boolean;
}

export interface SendCodeRequestDto {
    email: string;
    password?: string; // Optional depending on use case
}

export interface SendCodeResponseDto {
    code: string;
    expiration: string;
}

export interface VerifyCodeRequestDto {
    email: string;
    code: string;
}

export interface VerifyCodeResponseDto {
    verified: boolean;
}

export interface RefreshTokenRequestDto {
    refreshToken: string;
}

export interface RefreshTokenResponseDto {
    accessToken: string;
}

/**
 * 소셜 로그인 요청 DTO
 * @property idToken - Google OAuth에서 받은 ID Token (JWT)
 * @property provider - OAuth 제공자 ('GOOGLE')
 */
export interface SocialLoginRequestDto {
    idToken: string;
    provider: 'GOOGLE';
}


export interface ApiResponse<T> {
    success: boolean;
    data: T;
    msg: string;
    errorCode?: string;
}

// API Functions

// Login
export const login = async (data: LoginRequestDto) => {
    const response = await client.post<ApiResponse<LoginResponseDto>>('/auth/login', data) as unknown as ApiResponse<LoginResponseDto>;
    return response.data;
};

// Signup
export const signup = async (data: SignupRequestDto) => {
    const response = await client.post<ApiResponse<SignupResponseDto>>('/auth/signup', data) as unknown as ApiResponse<SignupResponseDto>;
    return response.data;
};

// Check Email
export const checkEmail = async (email: string) => {
    const response = await client.get<ApiResponse<EmailCheckResponseDto>>(`/auth/check-email?email=${email}`) as unknown as ApiResponse<EmailCheckResponseDto>;
    return response.data;
};

// Send Verification Code
export const sendVerificationCode = async (email: string) => {
    const response = await client.post<ApiResponse<SendCodeResponseDto>>('/auth/email/send-code', { email }) as unknown as ApiResponse<SendCodeResponseDto>;
    return response.data;
};

// Verify Code
export const verifyVerificationCode = async (data: VerifyCodeRequestDto) => {
    const response = await client.post<ApiResponse<VerifyCodeResponseDto>>('/auth/email/verify-code', data) as unknown as ApiResponse<VerifyCodeResponseDto>;
    return response.data;
};

// Refresh Token
export const refreshToken = async (token: string) => {
    const response = await client.post<ApiResponse<RefreshTokenResponseDto>>('/auth/refresh', { refreshToken: token }) as unknown as ApiResponse<RefreshTokenResponseDto>;
    return response.data;
};

// Request Password Reset (send 6-digit code to email)
export const requestPasswordReset = async (email: string) => {
    const response = await client.post<ApiResponse<{ expiration: number }>>(`/auth/password/forgot?email=${encodeURIComponent(email)}`) as unknown as ApiResponse<{ expiration: number }>;
    return response;
};

// Reset Password with email + code
export const resetPassword = async (data: { email: string; token: string; newPassword: string }) => {
    const response = await client.post<ApiResponse<{ msg: string }>>('/auth/password/reset', data) as unknown as ApiResponse<{ msg: string }>;
    return response;
};

// Change Password (while logged in)
export const changePassword = async (data: { currentPassword: string; newPassword: string }) => {
    const response = await client.put<ApiResponse<{ msg: string }>>('/auth/password', data) as unknown as ApiResponse<{ msg: string }>;
    return response;
};

// Logout
export const logout = async () => {
    try {
        await client.post('/auth/logout');
    } catch (e) {
        console.warn("Logout API failed", e);
    }
};

/**
 * 소셜 로그인 API
 * Google 등 OAuth 제공자의 ID Token을 백엔드로 전송하여 인증
 * 백엔드에서 ID Token 검증 후 자체 JWT (accessToken, refreshToken) 발급
 *
 * @param data - { idToken: string, provider: 'GOOGLE' | 'NAVER' }
 * @returns LoginResponseDto - accessToken, refreshToken, user 정보
 */
export const socialLogin = async (data: SocialLoginRequestDto) => {
    const response = await client.post<ApiResponse<LoginResponseDto>>(
        '/auth/social/login',
        data
    ) as unknown as ApiResponse<LoginResponseDto>;
    return response.data;
};
