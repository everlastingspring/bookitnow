import { FormEvent, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useSession } from "../context/SessionContext";
import { loginUser, registerUser, updateCurrentUser } from "../lib/api";

function formatMemberSince(createdAt?: string) {
  if (!createdAt) {
    return "Recently joined";
  }

  const value = new Date(createdAt);
  if (Number.isNaN(value.getTime())) {
    return createdAt;
  }

  return value.toLocaleDateString("en-IN", { dateStyle: "medium" });
}

export function AccountPage() {
  const navigate = useNavigate();
  const { user, setSession, token } = useSession();
  const [mode, setMode] = useState<"register" | "login">("register");
  const [registerForm, setRegisterForm] = useState({
    email: "",
    password: "",
    fullName: "",
    phone: ""
  });
  const [loginForm, setLoginForm] = useState({
    email: "",
    password: ""
  });
  const [profileForm, setProfileForm] = useState({
    email: "",
    fullName: "",
    phone: ""
  });
  const [status, setStatus] = useState(
    user ? "Your account is ready." : "Create your account to continue."
  );
  const [profileStatus, setProfileStatus] = useState("Keep your contact details up to date.");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSavingProfile, setIsSavingProfile] = useState(false);
  const [isEditingProfile, setIsEditingProfile] = useState(false);

  useEffect(() => {
    if (!user) {
      setProfileForm({ email: "", fullName: "", phone: "" });
      return;
    }

    setProfileForm({
      email: user.email,
      fullName: user.fullName,
      phone: user.phone
    });
    setIsEditingProfile(false);
  }, [user]);

  async function handleAuthSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    try {
      setIsSubmitting(true);
      if (mode === "register") {
        await registerUser(registerForm);
        const login = await loginUser({
          email: registerForm.email,
          password: registerForm.password
        });
        setSession({ user: login.user, token: login.accessToken });
        setStatus("Account created.");
      } else {
        const login = await loginUser(loginForm);
        setSession({ user: login.user, token: login.accessToken });
        setStatus("Welcome back.");
      }
      navigate("/");
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Unable to complete account action.");
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleProfileSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!user || !token) {
      setProfileStatus("Your session has expired. Sign in again.");
      return;
    }

    try {
      setIsSavingProfile(true);
      const updatedUser = await updateCurrentUser(profileForm);
      setSession({ user: updatedUser, token });
      setIsEditingProfile(false);
      setProfileStatus("Profile saved.");
    } catch (error) {
      setProfileStatus(error instanceof Error ? error.message : "Unable to update your profile.");
    } finally {
      setIsSavingProfile(false);
    }
  }

  return (
    <section className="content-section account-layout">
      {!user ? (
        <>
          <div className="section-heading">
            <h1>Join the fan list</h1>
            <p>Create your account to book seats and manage your details.</p>
          </div>

          <form className="account-form" onSubmit={handleAuthSubmit}>
            <div className="segmented-control" role="tablist" aria-label="Account mode">
              <button
                type="button"
                className={`segment${mode === "register" ? " segment--active" : ""}`}
                onClick={() => setMode("register")}
              >
                Register
              </button>
              <button
                type="button"
                className={`segment${mode === "login" ? " segment--active" : ""}`}
                onClick={() => setMode("login")}
              >
                Login
              </button>
            </div>
            {mode === "register" ? (
              <>
                <label className="form-field">
                  <span>Full name</span>
                  <input
                    value={registerForm.fullName}
                    onChange={(event) => setRegisterForm({ ...registerForm, fullName: event.target.value })}
                    placeholder="Aster Vale Fan"
                  />
                </label>
                <label className="form-field">
                  <span>Email</span>
                  <input
                    type="email"
                    value={registerForm.email}
                    onChange={(event) => setRegisterForm({ ...registerForm, email: event.target.value })}
                    placeholder="fan@example.com"
                  />
                </label>
                <label className="form-field">
                  <span>Phone</span>
                  <input
                    value={registerForm.phone}
                    onChange={(event) => setRegisterForm({ ...registerForm, phone: event.target.value })}
                    placeholder="+918277737899"
                  />
                </label>
              </>
            ) : (
              <label className="form-field">
                <span>Email</span>
                <input
                  type="email"
                  value={loginForm.email}
                  onChange={(event) => setLoginForm({ ...loginForm, email: event.target.value })}
                  placeholder="fan@example.com"
                />
              </label>
            )}
            <label className="form-field">
              <span>Password</span>
              <input
                type="password"
                value={mode === "register" ? registerForm.password : loginForm.password}
                onChange={(event) =>
                  mode === "register"
                    ? setRegisterForm({ ...registerForm, password: event.target.value })
                    : setLoginForm({ ...loginForm, password: event.target.value })
                }
                placeholder="Minimum 8 characters"
              />
            </label>
            <button type="submit" className="primary-link button-reset" disabled={isSubmitting}>
              {isSubmitting ? "Submitting..." : mode === "register" ? "Create account" : "Login"}
            </button>
            <p className="status-banner">{status}</p>
          </form>
        </>
      ) : (
        <form className="account-form account-form--profile" onSubmit={handleProfileSubmit}>
          <div className="section-heading account-form__heading">
            <h1>{user.fullName}</h1>
            <p>Update the details linked to your bookings and notifications.</p>
          </div>

          <div className="account-profile-card">
            <div className="account-profile-card__header">
              <div>
                <h2>Account details</h2>
              </div>
              {!isEditingProfile ? (
                <button
                  type="button"
                  className="secondary-link"
                  onClick={() => {
                    setProfileForm({
                      email: user.email,
                      fullName: user.fullName,
                      phone: user.phone
                    });
                    setProfileStatus("Edit your details, then save.");
                    setIsEditingProfile(true);
                  }}
                >
                  Edit profile
                </button>
              ) : (
                <div className="account-actions">
                  <button type="submit" className="primary-link button-reset" disabled={isSavingProfile}>
                    {isSavingProfile ? "Saving..." : "Save profile"}
                  </button>
                  <button
                    type="button"
                    className="ghost-action"
                    onClick={() => {
                      setProfileForm({
                        email: user.email,
                        fullName: user.fullName,
                        phone: user.phone
                      });
                      setProfileStatus("Edit cancelled.");
                      setIsEditingProfile(false);
                    }}
                  >
                    Cancel
                  </button>
                </div>
              )}
            </div>

            <div className="account-edit-grid">
              <label className="form-field">
                <span>Full name</span>
                <input
                  value={profileForm.fullName}
                  disabled={!isEditingProfile}
                  onChange={(event) => setProfileForm({ ...profileForm, fullName: event.target.value })}
                />
              </label>
              <label className="form-field">
                <span>Email</span>
                <input
                  type="email"
                  value={profileForm.email}
                  disabled={!isEditingProfile}
                  onChange={(event) => setProfileForm({ ...profileForm, email: event.target.value })}
                />
              </label>
              <label className="form-field">
                <span>Phone</span>
                <input
                  value={profileForm.phone}
                  disabled={!isEditingProfile}
                  placeholder="+918277737899"
                  onChange={(event) => setProfileForm({ ...profileForm, phone: event.target.value })}
                />
              </label>
            </div>

            <div className="account-summary__meta">
              <span>Member since</span>
              <strong>{formatMemberSince(user.createdAt)}</strong>
            </div>
          </div>

          <p className="status-banner">{profileStatus}</p>
        </form>
      )}
    </section>
  );
}
