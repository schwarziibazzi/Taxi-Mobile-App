# 🧪 Real-Time Taxi App Testing Guide

## 🚀 **Complete Testing Checklist**

### **Phase 1: Authentication & Auto-Login Testing**

#### ✅ **Test 1: Auto-Login Functionality**
1. **Login as any user type** (Passenger/Driver/Admin)
2. **Close the app completely**
3. **Reopen the app**
4. **Expected Result**: Should automatically log you in and navigate to the correct dashboard

#### ✅ **Test 2: Session Management**
1. **Login and use the app for a while**
2. **Check if user stays logged in** across different activities
3. **Expected Result**: No need to re-login when switching between activities

#### ✅ **Test 3: Logout Functionality**
1. **Login as any user**
2. **Click logout button**
3. **Expected Result**: Should return to login screen and require re-authentication

---

### **Phase 2: Location Tracking Testing**

#### ✅ **Test 4: Driver Location Tracking**
1. **Login as a driver**
2. **Go to Driver Dashboard**
3. **Click "Go Online"**
4. **Expected Result**: 
   - Status should show "Online"
   - Location tracking should start
   - Should see "📍 Location tracking active" message

#### ✅ **Test 5: Passenger Location Tracking**
1. **Login as a passenger**
2. **Go to User Dashboard**
3. **Expected Result**: Location tracking should start automatically

#### ✅ **Test 6: Location Updates**
1. **Move around while logged in**
2. **Check Firestore database** (if you have access)
3. **Expected Result**: Location should update in `userLocations` collection

---

### **Phase 3: Real-Time Ride Booking Testing**

#### ✅ **Test 7: Book a Ride (Passenger)**
1. **Login as passenger**
2. **Go to "Book Ride"**
3. **Fill in pickup and destination**
4. **Click "Book Ride"**
5. **Expected Result**: 
   - Should show "Ride request sent successfully!"
   - Should automatically open real-time tracking screen
   - Should see ride status as "PENDING"

#### ✅ **Test 8: Accept Ride (Driver)**
1. **Login as driver**
2. **Go to "View Requests"**
3. **Should see the ride request from Test 7**
4. **Click on the ride request**
5. **Click "Accept"**
6. **Expected Result**: 
   - Should show "Ride accepted successfully!"
   - Should open real-time tracking screen
   - Ride status should change to "ACCEPTED"

#### ✅ **Test 9: Real-Time Ride Tracking**
1. **From the tracking screen** (after Test 8)
2. **Expected Result**: 
   - Should see driver location on map
   - Should see real-time updates
   - Should see estimated arrival time
   - Should be able to chat with driver

---

### **Phase 4: Real-Time Messaging Testing**

#### ✅ **Test 10: Driver-Passenger Chat**
1. **From the tracking screen**
2. **Type a message in the chat**
3. **Click "Send"**
4. **Expected Result**: Message should appear in chat immediately

#### ✅ **Test 11: Location Sharing**
1. **From the tracking screen**
2. **Click the location button (📍)**
3. **Expected Result**: Should send location message in chat

#### ✅ **Test 12: Ride Status Updates**
1. **As driver, click "Start Ride"**
2. **Expected Result**: 
   - Status should change to "IN PROGRESS"
   - Passenger should see the update
   - Should see system message in chat

---

### **Phase 5: Push Notifications Testing**

#### ✅ **Test 13: Ride Request Notifications**
1. **As driver, go online**
2. **As passenger, book a ride**
3. **Expected Result**: Driver should get notification about new ride request

#### ✅ **Test 14: Ride Status Notifications**
1. **Accept a ride as driver**
2. **Expected Result**: Passenger should get notification that ride was accepted

---

### **Phase 6: Offline Support Testing**

#### ✅ **Test 15: Offline Ride Booking**
1. **Turn off internet connection**
2. **Try to book a ride**
3. **Expected Result**: Should still work and queue the operation

#### ✅ **Test 16: Auto-Sync When Online**
1. **Turn internet back on**
2. **Expected Result**: Queued operations should sync automatically

---

### **Phase 7: Admin Features Testing**

#### ✅ **Test 17: Admin Dashboard**
1. **Login as admin**
2. **Expected Result**: Should see admin dashboard with monitoring options

#### ✅ **Test 18: Real-Time Monitoring**
1. **As admin, go to "View Rides"**
2. **Expected Result**: Should see all rides in real-time

---

## 🔧 **Testing Commands**

### **Build and Run the App:**
```bash
# Clean and build
./gradlew clean build

# Run on device/emulator
./gradlew installDebug
```

### **Check Firebase Connection:**
```bash
# Verify Firebase is connected
# Check google-services.json is in place
# Test Firebase Auth and Firestore
```

---

## 🐛 **Common Issues & Solutions**

### **Issue 1: Location Permission Denied**
**Solution**: 
- Go to Settings > Apps > Your App > Permissions
- Enable Location permission

### **Issue 2: Firebase Connection Failed**
**Solution**: 
- Check internet connection
- Verify google-services.json is correct
- Check Firebase project settings

### **Issue 3: Real-Time Updates Not Working**
**Solution**: 
- Check internet connection
- Verify Firestore security rules
- Check if user is properly authenticated

### **Issue 4: Location Tracking Not Starting**
**Solution**: 
- Enable location permissions
- Check if GPS is enabled
- Verify location services are working

---

## 📱 **Testing on Different Devices**

### **Test on Multiple Devices:**
1. **Device 1**: Login as passenger
2. **Device 2**: Login as driver
3. **Test real-time communication** between devices

### **Test Network Conditions:**
1. **WiFi**: Test on stable WiFi
2. **Mobile Data**: Test on mobile data
3. **Poor Connection**: Test with weak signal

---

## ✅ **Success Criteria**

Your app is working correctly if:

- ✅ **Auto-login works** - No need to re-login
- ✅ **Location tracking works** - Real-time location updates
- ✅ **Ride booking works** - Can book and track rides
- ✅ **Real-time chat works** - Driver-passenger communication
- ✅ **Notifications work** - Get alerts for ride updates
- ✅ **Offline support works** - Functions without internet
- ✅ **Admin monitoring works** - Can monitor all rides

---

## 🎉 **Final Test: Complete User Journey**

### **Full User Journey Test:**
1. **Passenger books ride** → Real-time tracking starts
2. **Driver gets notification** → Accepts ride
3. **Real-time tracking** → Both see live updates
4. **Chat communication** → Driver and passenger chat
5. **Ride completion** → Status updates in real-time

**If all steps work smoothly, your real-time taxi app is production-ready!** 🚗💨
