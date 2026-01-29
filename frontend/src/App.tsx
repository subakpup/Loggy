import React from 'react';
import MainPage from './MainPage';
import TeamPage from './TeamPage';
import MeetingPage from './MeetingPage';
import IssuePage from './IssuePage';
import PullRequestPage from './PullRequestPage';
import DecisionPage from './DecisionPage';
import WelcomePage from './WelcomePage';
import LoginPage from './LoginPage';
import SignupPage from './SignupPage';
import DirectMessage from './DirectMessage';
import DirectMessagePage from './DirectMessagePage';
import MyPage from './MyPage';
import SearchPage from './SearchPage';

function App() {
  return (
    <>
      <IssuePage />       {/* 현재 메인 화면 */}
      <DirectMessage />   {/* 2. 항상 떠 있는 DM 버튼 */}
    </>
  );
}

export default App;