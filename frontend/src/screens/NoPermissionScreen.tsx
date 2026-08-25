interface Props {
  username: string;
}

export default function NoPermissionScreen({ username }: Props) {
  return (
    <div>
      <h1>沒有權限</h1>
      <p>
        您已以 <strong>{username}</strong> 身分登入，但沒有使用此工具的權限。
      </p>
    </div>
  );
}
