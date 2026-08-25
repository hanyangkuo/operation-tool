import { useEffect } from 'react';
import { useMe } from './api/useMe';
import { LOGIN_URL } from './api/me';
import NoPermissionScreen from './screens/NoPermissionScreen';
import MainShellScreen from './screens/MainShellScreen';

export default function App() {
  const { data, isLoading, isError } = useMe();

  useEffect(() => {
    if (data?.status === 'unauthenticated') {
      window.location.href = LOGIN_URL;
    }
  }, [data]);

  if (isLoading || data?.status === 'unauthenticated') {
    return <p>載入中…</p>;
  }
  if (isError || !data) {
    return <p>發生錯誤，請重新整理頁面。</p>;
  }
  if (!data.me.admin) {
    return <NoPermissionScreen username={data.me.preferredUsername} />;
  }
  return <MainShellScreen username={data.me.preferredUsername} />;
}
