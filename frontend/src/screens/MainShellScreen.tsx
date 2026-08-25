interface Props {
  username: string;
}

export default function MainShellScreen({ username }: Props) {
  return (
    <div>
      <h1>Operation Tools</h1>
      <p>已登入：{username}</p>
    </div>
  );
}
