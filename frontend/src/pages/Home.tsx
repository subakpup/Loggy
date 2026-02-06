import { useAuth } from '../contexts/AuthContext';
import Main from './Main';
import Welcome from './Welcome';

/**
 * 홈 페이지 - 인증 상태에 따라 다른 페이지 표시
 * - 로그인 상태: Main 페이지
 * - 비로그인 상태: Welcome 페이지
 */
const HomePage = () => {
    const { isAuthenticated, isLoading } = useAuth();

    if (isLoading) {
        return (
            <div className="flex h-screen bg-[#0d1117] items-center justify-center">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[#58a6ff]"></div>
            </div>
        );
    }

    return isAuthenticated ? <Main /> : <Welcome />;
};

export default HomePage;
