import { useState } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { LinearGradient } from "expo-linear-gradient";
import { Link, router } from "expo-router";
import { HttpError } from "../src/api";
import { dashboardPath, useAuth } from "../src/auth";
import { Button, Field } from "../src/components/Ui";
import { colors, radius, space } from "../src/theme";

const demos = [
  { role: "Admin", email: "ivan.p@example.net" },
  { role: "Doctor", email: "ivan.p@example.net" },
  { role: "Nurse", email: "iris.p@example.org" },
  { role: "Patient", email: "carlos.r@example.net" },
];

export default function LoginScreen() {
  const { login } = useAuth();
  const [email, setEmail] = useState("carlos.r@example.net");
  const [password, setPassword] = useState("ClinicDemo!23");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit() {
    setBusy(true);
    setError("");
    try {
      const user = await login(email.trim(), password);
      router.replace(dashboardPath(user.role) as never);
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not sign in. Is the API running?");
    } finally {
      setBusy(false);
    }
  }

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === "ios" ? "padding" : undefined}>
      <ScrollView contentContainerStyle={{ flexGrow: 1 }} keyboardShouldPersistTaps="handled">
        <LinearGradient colors={[colors.tealDeep, "#0B4F4A"]} style={styles.hero}>
          <Text style={styles.brand}>ARNVITA</Text>
          <Text style={styles.heroTitle}>Care that{"\n"}feels unhurried.</Text>
          <Text style={styles.heroBody}>
            Vitaline keeps a small clinic’s calendar honest and its charts intact.
          </Text>
        </LinearGradient>
        <View style={styles.sheet}>
          <Text style={styles.sheetTitle}>Sign in</Text>
          <Text style={styles.muted}>Use a demo account or your own patient login.</Text>
          <View style={{ gap: 14, marginTop: 18 }}>
            <Field label="Email" autoCapitalize="none" keyboardType="email-address" value={email} onChangeText={setEmail} />
            <Field label="Password" secureTextEntry value={password} onChangeText={setPassword} />
            {error ? <Text style={styles.error}>{error}</Text> : null}
            <Button label={busy ? "Signing in…" : "Enter clinic"} onPress={submit} disabled={busy} />
          </View>
          <View style={styles.demoGrid}>
            {demos.map((demo) => (
              <Pressable
                key={demo.email}
                style={styles.demo}
                onPress={() => {
                  setEmail(demo.email);
                  setPassword("ClinicDemo!23");
                }}
              >
                <Text style={styles.demoRole}>{demo.role}</Text>
                <Text style={styles.demoEmail}>{demo.email}</Text>
              </Pressable>
            ))}
          </View>
          <Link href="/register" style={styles.link}>
            New patient? Create an account
          </Link>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  hero: { paddingTop: 72, paddingHorizontal: space.lg, paddingBottom: 36 },
  brand: { color: colors.sea, letterSpacing: 3, fontWeight: "700", fontSize: 12 },
  heroTitle: { color: colors.white, fontSize: 36, fontWeight: "600", marginTop: 16, lineHeight: 42 },
  heroBody: { color: "rgba(255,255,255,0.82)", marginTop: 12, fontSize: 16, lineHeight: 22, maxWidth: 320 },
  sheet: {
    flex: 1,
    backgroundColor: colors.foam,
    marginTop: -18,
    borderTopLeftRadius: 28,
    borderTopRightRadius: 28,
    padding: space.lg,
  },
  sheetTitle: { fontSize: 28, fontWeight: "600", color: colors.ink },
  muted: { color: colors.muted, marginTop: 6 },
  error: { color: colors.clay },
  demoGrid: { flexDirection: "row", flexWrap: "wrap", gap: 8, marginTop: 18 },
  demo: {
    width: "48%",
    backgroundColor: colors.white,
    borderRadius: radius.sm,
    borderWidth: 1,
    borderColor: colors.mist,
    padding: 10,
  },
  demoRole: { fontWeight: "700", color: colors.ink },
  demoEmail: { color: colors.muted, fontSize: 11, marginTop: 2 },
  link: { marginTop: 18, color: colors.teal, fontWeight: "700" },
});
