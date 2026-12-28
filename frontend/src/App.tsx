import { Navigate, Route, Routes } from 'react-router'
import { AuthProvider } from './context/AuthProvider'
import DeviceRegistrationPage from './pages/DeviceRegistrationPage'

function App() {
  return (
      <AuthProvider>
        <Routes>
          <Route
              path="/devices"
              element={<DeviceRegistrationPage />}
          />

          <Route
              path="*"
              element={<Navigate to="/devices" replace />}
          />
        </Routes>
      </AuthProvider>
  )
}

export default App