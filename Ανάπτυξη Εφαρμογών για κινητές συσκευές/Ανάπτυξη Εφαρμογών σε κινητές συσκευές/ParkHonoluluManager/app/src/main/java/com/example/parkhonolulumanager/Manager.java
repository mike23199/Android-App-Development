package com.example.parkhonolulumanager;

import android.content.Context;
import android.util.Log;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.SignInMethodQueryResult;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.PropertyName;

import java.util.HashMap;
import java.util.Map;

public class Manager {

    private String name;
    private String surname;
    private String email;
    private String password;
    private String phone;
    private String role;

    private static final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private static final String COLLECTION_NAME = "Manager";

    private Context appContext;

    public Manager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    // Empty constructor for Firestore
    public Manager() {
    }

    // Constructor
    public Manager(String name, String email) {
        this.name = name;
        this.email = email;
    }

    // Full constructor
    public Manager(String name, String surname, String email, String password, String phone) {
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.password = password;
        this.phone = phone;
        this.role = "Manager";
    }

    // Getters and setters
    @PropertyName("Name")
    public String getName() { return name; }
    @PropertyName("Name")
    public void setName(String name) { this.name = name; }

    @PropertyName("Surname")
    public String getSurname() { return surname; }
    @PropertyName("Surname")
    public void setSurname(String surname) { this.surname = surname; }

    @PropertyName("Email")
    public String getEmail() { return email; }
    @PropertyName("Email")
    public void setEmail(String email) { this.email = email; }

    @PropertyName("Password")
    public String getPassword() { return password; }
    @PropertyName("Password")
    public void setPassword(String password) { this.password = password; }

    @PropertyName("Phone")
    public String getPhone() { return phone; }
    @PropertyName("Phone")
    public void setPhone(String phone) { this.phone = phone; }

    @PropertyName("role")
    public String getRole() { return role; }
    @PropertyName("role")
    public void setRole(String role) { this.role = role; }

    public static void login(String email, String password,
                             OnSuccessListener<FirebaseUser> onSuccess,
                             OnFailureListener onFailure) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    onSuccess.onSuccess(user);
                })
                .addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthInvalidUserException ||
                            e instanceof FirebaseAuthInvalidCredentialsException) {
                        onFailure.onFailure(e);
                    } else if (e instanceof FirebaseAuthException) {
                        onFailure.onFailure(e);
                    } else {
                        onFailure.onFailure(new FirebaseAuthException("UNKNOWN_ERROR", e.getMessage()));
                    }
                });
    }

    public static void loginAsManager(String email, String password,
                                      OnSuccessListener<FirebaseUser> onSuccess,
                                      OnFailureListener onFailure) {
        login(email, password,
                user -> { // user is FirebaseUser here
                    fetchRole(email,
                            role -> {
                                Log.d("LOGIN", "Role is: " + role);
                                if ("Manager".equalsIgnoreCase(role)) {
                                    onSuccess.onSuccess(user); // pass the user
                                } else {
                                    onFailure.onFailure(new Exception("User is not a Manager"));
                                    // Optionally sign out the user here because role is not Manager
                                    FirebaseAuth.getInstance().signOut();
                                }
                            },
                            onFailure);
                },
                e -> {
                    Log.e("LOGIN", "Login failed: " + e.getMessage());
                    onFailure.onFailure(e);
                });
    }

    public static void verifyManagerEmail(String email, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        FirebaseFirestore.getInstance().collection("Manager")
                .whereEqualTo("Email", email)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        onSuccess.onSuccess(null);
                    } else {
                        onFailure.onFailure(new FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "No account found with this email."));
                    }
                })
                .addOnFailureListener(onFailure);
    }
    // Create Firebase Auth user and save Manager data to Firestore
    public void registerNewManager(Context appContext, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String id = email.trim().toLowerCase();

        FirebaseOptions options = new FirebaseOptions.Builder()
                .setApiKey("AIzaSyADiaoPTB-vRW6aNG0I4Mn23dAdbfnnSmA")
                .setApplicationId("1:632821491354:android:79d60516a29957915e6123")
                .setProjectId("parkhonolulu")
                .build();

        FirebaseApp tempApp;
        try {
            tempApp = FirebaseApp.initializeApp(appContext, options, "TempApp");
        } catch (IllegalStateException e) {
            tempApp = FirebaseApp.getInstance("TempApp");
        }

        FirebaseApp finalTempApp = tempApp;  // ✅ τελική αναφορά για χρήση σε lambdas
        FirebaseAuth tempAuth = FirebaseAuth.getInstance(finalTempApp);

        tempAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    Map<String, Object> managerData = new HashMap<>();
                    managerData.put("Email", email);
                    managerData.put("Phone", phone);
                    managerData.put("Name", name);
                    managerData.put("Surname", surname);
                    managerData.put("role", "Manager");

                    db.collection(COLLECTION_NAME).document(id)
                            .set(managerData)
                            .addOnSuccessListener(unused -> {
                                Log.d("Manager", "Manager created via secondary auth.");
                                finalTempApp.delete();  // ✅ χρήση της τελικής μεταβλητής
                                onSuccess.onSuccess(null);
                            })
                            .addOnFailureListener(e -> {
                                Log.e("Manager", "Firestore save failed: " + e.getMessage());
                                finalTempApp.delete();
                                onFailure.onFailure(e);
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e("Manager", "Auth user creation failed: " + e.getMessage());
                    finalTempApp.delete();
                    onFailure.onFailure(e);
                });
    }
    // Save Manager to Firestore with email as document ID
    public void saveToDatabase(OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        String currentEmail = FirebaseAuth.getInstance().getCurrentUser().getEmail();

        db.collection(COLLECTION_NAME)
                .whereEqualTo("Email", currentEmail)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        String docId = querySnapshot.getDocuments().get(0).getId();

                        Map<String, Object> managerData = new HashMap<>();
                        managerData.put("Name", name);
                        managerData.put("Surname", surname);
                        managerData.put("Email", email);
                        managerData.put("Password", password);
                        managerData.put("Phone", phone);
                        managerData.put("role", role);

                        db.collection(COLLECTION_NAME).document(docId)
                                .set(managerData)
                                .addOnSuccessListener(onSuccess)
                                .addOnFailureListener(onFailure);
                    } else {
                        onFailure.onFailure(new Exception("Manager document not found"));
                    }
                })
                .addOnFailureListener(onFailure);
    }


    // Generic private fetch helper
    public static void fetchCurrentManager(OnSuccessListener<Manager> onSuccess, OnFailureListener onFailure) {

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            // User not logged in, call failure callback and return
            onFailure.onFailure(new Exception("No logged in user found"));
            return;
        }

        String email = currentUser.getEmail();
        if (email == null) {
            onFailure.onFailure(new Exception("Current user email is null"));
            return;
        }

        if (email == null) {
            onFailure.onFailure(new Exception("No authenticated user"));
            return;
        }

        db.collection("Manager")
                .whereEqualTo("Email", email)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot document = querySnapshot.getDocuments().get(0);
                        Manager manager = document.toObject(Manager.class);
                        onSuccess.onSuccess(manager);
                    } else {
                        onFailure.onFailure(new Exception("Manager not found"));
                    }
                })
                .addOnFailureListener(onFailure);
    }


    private static void fetchField(String email, String fieldName, OnSuccessListener<Object> onSuccess, OnFailureListener onFailure) {
        db.collection(COLLECTION_NAME)
                .whereEqualTo("Email", email)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot document = querySnapshot.getDocuments().get(0); // πάρε το πρώτο που ταιριάζει
                        Object value = document.get(fieldName);
                        onSuccess.onSuccess(value);
                    } else {
                        onFailure.onFailure(new Exception("Document not found"));
                    }
                })
                .addOnFailureListener(onFailure);
    }

    // Async fetchers for each field by email
    public static void fetchName(String email, OnSuccessListener<String> onSuccess, OnFailureListener onFailure) {
        fetchField(email, "Name",
                value -> onSuccess.onSuccess(value != null ? (String) value : null),
                onFailure);
    }

    public static void fetchSurname(String email, OnSuccessListener<String> onSuccess, OnFailureListener onFailure) {
        fetchField(email, "Surname",
                value -> onSuccess.onSuccess(value != null ? (String) value : null),
                onFailure);
    }

    public static void fetchPhone(String email, OnSuccessListener<String> onSuccess, OnFailureListener onFailure) {
        fetchField(email, "Phone",
                value -> onSuccess.onSuccess(value != null ? (String) value : null),
                onFailure);
    }

    public static void fetchRole(String email, OnSuccessListener<String> onSuccess, OnFailureListener onFailure) {
        fetchField(email, "role",
                value -> onSuccess.onSuccess(value != null ? (String) value : null),
                onFailure);
    }

    public static void fetchPassword(String email, OnSuccessListener<String> onSuccess, OnFailureListener onFailure) {
        fetchField(email, "Password",
                value -> onSuccess.onSuccess(value != null ? (String) value : null),
                onFailure);
    }

    public static void fetchEmail(String email, OnSuccessListener<String> onSuccess, OnFailureListener onFailure) {
        fetchField(email, "Email",
                value -> onSuccess.onSuccess(value != null ? (String) value : null),
                onFailure);
    }

}
