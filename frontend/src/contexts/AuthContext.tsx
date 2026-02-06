import React, { createContext, useContext, useState, useEffect } from 'react';
import { login as loginApi, logout as logoutApi, signup as signupApi } from '../api/auth';
import { updateMyProfile, updateMyStatus, getMyProfile } from '../api/user';
import type { LoginRequestDto, SignupRequestDto } from '../api/auth';

interface User {
    id: number;
    email: string;
    name: string;
    status?: string;
    avatarUrl?: string; // Optional for now
}

interface AuthContextType {
    user: User | null;
    isAuthenticated: boolean;
    isLoading: boolean;
    login: (data: LoginRequestDto) => Promise<void>;
    signup: (data: SignupRequestDto) => Promise<void>;
    logout: () => Promise<void>;
    updateUser: (updates: Partial<User>) => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
    const [user, setUser] = useState<User | null>(null);
    const [isAuthenticated, setIsAuthenticated] = useState(false);
    const [isLoading, setIsLoading] = useState(true);

    // Check for existing token on mount and validate by fetching user profile
    useEffect(() => {
        const initAuth = async () => {
            const token = localStorage.getItem('accessToken');
            if (token) {
                try {
                    // Validate token by fetching user profile
                    // If token is expired, interceptor will auto-refresh
                    const profile = await getMyProfile();

                    const user: User = {
                        id: profile.id,
                        email: profile.email,
                        name: profile.displayName,
                        status: profile.status,
                    };

                    setUser(user);
                    localStorage.setItem('user', JSON.stringify(user));
                    setIsAuthenticated(true);
                } catch (error) {
                    // Token validation failed (refresh also failed)
                    // Interceptor already cleared localStorage and redirected
                    console.error('Token validation failed:', error);
                    setUser(null);
                    setIsAuthenticated(false);
                }
            }
            setIsLoading(false);
        };
        initAuth();
    }, []);

    const updateUser = async (updates: Partial<User>) => {
        if (!user) return;

        try {
            // 1. Update Profile (Name)
            if (updates.name && updates.name !== user.name) {
                await updateMyProfile({ displayName: updates.name });
            }

            // 2. Update Status
            if (updates.status && updates.status !== user.status) {
                await updateMyStatus(updates.status);
            }

            // 3. Update Local State
            const updatedUser = { ...user, ...updates };
            setUser(updatedUser);
            localStorage.setItem('user', JSON.stringify(updatedUser)); // Persist change

        } catch (error) {
            console.error("Failed to update user:", error);
            // Optionally revert local state or show error
        }
    };

    const login = async (data: LoginRequestDto) => {
        try {
            const result = await loginApi(data);

            // Store Tokens
            localStorage.setItem('accessToken', result.accessToken);
            localStorage.setItem('refreshToken', result.refreshToken);

            // Set User State using actual backend response
            const user: User = {
                id: result.user.id,
                email: data.email,
                name: result.user.displayName,
            };

            setUser(user);
            localStorage.setItem('user', JSON.stringify(user));
            setIsAuthenticated(true);

        } catch (error) {
            throw error;
        }
    };

    const signup = async (data: SignupRequestDto) => {
        try {
            await signupApi(data);
            // Auto login after signup? Or require explicit login?
            // Usually explicit login.
        } catch (error) {
            throw error;
        }
    };

    const logout = async () => {
        await logoutApi();
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        localStorage.removeItem('user');
        setUser(null);
        setIsAuthenticated(false);
    };

    return (
        <AuthContext.Provider value={{ user, isAuthenticated, isLoading, login, signup, logout, updateUser }}>
            {children}
        </AuthContext.Provider>
    );
};

export const useAuth = () => {
    const context = useContext(AuthContext);
    if (context === undefined) {
        throw new Error('useAuth must be used within an AuthProvider');
    }
    return context;
};
