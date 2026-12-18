import { RouterProvider } from 'react-router-dom';
import type { createBrowserRouter } from 'react-router-dom';

interface AppProps {
  router: ReturnType<typeof createBrowserRouter>;
}

export default function App({ router }: AppProps) {
  return <RouterProvider router={router} fallbackElement={<div>Loading...</div>} />;
}