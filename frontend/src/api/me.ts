export interface Me {
  preferredUsername: string;
  admin: boolean;
}

export type MeResult = { status: 'authenticated'; me: Me } | { status: 'unauthenticated' };

export const LOGIN_URL = '/oauth2/authorization/keycloak';

export async function fetchMe(): Promise<MeResult> {
  // redirect: 'manual' 是刻意的——預設 fetch 會自動跟隨 302，而未登入時
  // /api/me 的 302 導向 Keycloak（不同源），XHR 跟過去只會撞上 CORS 錯誤。
  // 用 manual 攔下來，改用整頁導向讓瀏覽器自己走完 OIDC 流程。
  const response = await fetch('/api/me', { redirect: 'manual' });

  if (response.type === 'opaqueredirect') {
    return { status: 'unauthenticated' };
  }
  if (!response.ok) {
    throw new Error(`Unexpected response from /api/me: ${response.status}`);
  }
  const me = (await response.json()) as Me;
  return { status: 'authenticated', me };
}
