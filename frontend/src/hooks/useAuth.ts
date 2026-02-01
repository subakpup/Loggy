/**
 * 인증 상태 관리 hook
 */
export const useAuth = () => {
  // localStorage에서 토큰 확인
  const token = localStorage.getItem('accessToken');
  const isLoggedIn = !!token;

  const login = (accessToken: string) => {
    localStorage.setItem('accessToken', accessToken);
  };

  const logout = () => {
    localStorage.removeItem('accessToken');
  };

  return {
    isLoggedIn,
    login,
    logout,
  };
};
