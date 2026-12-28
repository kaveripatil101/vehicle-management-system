import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Scanner;
import java.util.TimeZone;

class Vehicle
{
	   String plate; // stores vehicle number (unique identifier)
	   long inTime; // stores entry time in milliseconds
	   String type; // stores type of vehicle
	   int slot; // stores allocated parking slot number
	   Vehicle(String p, String t, int s) 
	   {
	       plate = p; // assign plate number
	       type = t; // assign vehicle type
	       slot = s; // assign slot number
	       inTime = System.currentTimeMillis(); // stores current system time as entry time
	   }
	   double getRate() // base method for rate (will be overridden in child classes)
	   {
	       return 0; // default value (not used directly)
	   }
	   long getOutTime() // returns exit time (current system time)
	   {
	       return System.currentTimeMillis();
	   }
	   double getHours() // calculates parking duration in hours 
	   {
	       long outTime = getOutTime();
	       double hrs = (outTime - inTime) / (1000.0 * 60 * 60); // convert milliseconds to hours
	       if (hrs < 1) hrs = 1; // Ensure minimum charge is for 1 hour
	       return hrs;
	   }
	   double getBill() // calculates total bill based on hours and rate
	   {
	       return getHours() * getRate();
	   }
	   String getFormattedTime(long time) // converts time into readable format (date + time)
	   {
	       SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss"); //define date format
	       sdf.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata")); // set IST
	       return sdf.format(new Date(time)); // return formatted date
	   }
}

	// For a Car
	class Car extends Vehicle 
	{
	   Car(String p, int s) // constructor calls parent constructor using super
	   {
	       super(p, "Car", s);
	   }
	   double getRate() // overrides getRate() method (polymorphism)
	   {
	       return 5; //car parking rate = ₹5 per hour
	   }
	}

	// For a Bike
	class Bike extends Vehicle 
	{
	   Bike(String p, int s) 
	   {
	       super(p, "Bike", s);
	   }
	   double getRate() 
	   {
	       return 2;
	   }
	}
	// System class
	class SystemApp 
	{
	   Scanner sc = new Scanner(System.in); // scanner object for taking user input
	   
	   ArrayList<String> users = new ArrayList<>();
	   // stores usernames (admin accounts)
	   ArrayList<String> pass = new ArrayList<>();
	   // stores passwords
	   ArrayList<Vehicle> list = new ArrayList<>();
	   // stores all parked vehicle records
	   
	   int TOTAL_SLOTS = 10; // total number of slots available
	   Vehicle[] slots = new Vehicle[TOTAL_SLOTS]; // array used for slot management 
	   
	   // ---------------- ADMIN ----------------
	   void register() 
	   {
	       System.out.print("Enter username: ");
	       String u = sc.next(); // input username
	       System.out.print("Enter password: ");
	       String p = sc.next(); // input password
	       users.add(u); // add username to list
	       pass.add(p); // add password to list
	       System.out.println("Admin Registered");
	   }
	   void login()
	   {
	       System.out.print("Enter username: ");
	       String u = sc.next();
	       
	       for (int i = 0; i < users.size(); i++) // Loop through stored users
	       {
	           if (users.get(i).equals(u))
	           {
				System.out.print("Enter password: ");
	            String p = sc.next();
	               if (pass.get(i).equals(p))
	               {
	                   System.out.println("Login Successful!!!");
	                   menu2();
	                   return;
	               }
	               else
	               {
	                   System.out.println("Wrong Password...");
	                   return;
	               }
	           }
	       }
	       System.out.println("Invalid Username. Try Again...");
	   }
	   // ---------------- MENU ----------------
	   void menu2() {
	       int ch;
	       do {
	           System.out.println("\n----- Menu -----");
	           System.out.println("\n1. Park Vehicle");
	           System.out.println("2. Unpark Vehicle (Bill)");
	           System.out.println("3. View Status");
	           System.out.println("4. Search Vehicle");
	           System.out.println("5. Logout");
	           System.out.println("Enter choice: ");
	           ch = sc.nextInt();
	           switch (ch)
	           {
	               case 1:
	               	park(); // call park method
	               	break;
	               	
	               case 2:
	               	unpark(); // call unpark method
	               	break;
	               	
	               case 3:
	               	view(); // display parking status
	               	break;
	               	
	               case 4:
	               	search(); // search vehicle
	               	break;
	               	
	               case 5:
	               	System.out.println("Logged Out");
	               	break;
	               	
	               default:
	               	System.out.println("Invalid Choice");
	           }
	       } while (ch != 5); // loop until logout
	   }
	   
	   // ---------------- PARK ----------------
	   
	   void park() 
	   {
	       int slotIndex = -1;
	       for (int i = 0; i < TOTAL_SLOTS; i++) //find first empty slot
	       {
	           if (slots[i] == null) {
	               slotIndex = i;
	               break;
	           }
	       }
	       
	       if (slotIndex == -1) // if no slot available
	       {
	           System.out.println("Parking Full");
	           return;
	       }
		   String p="";
		   do { 
			   System.out.println("Enter Plate (Format : ABC1234) : ");
		       p = sc.next();
			   if(!p.matches("[A-Z]{3}[0-9]{4}")){
				System.out.println("Invalid Number Plate. Try Again...");
			   }
		   } while (!p.matches("[A-Z]{3}[0-9]{4}"));
		   
	       System.out.print("Enter 1 for Car or 2 for Bike: ");
	       int t = sc.nextInt();
	       
	       if (t == 1) 
	       {
	           slots[slotIndex] = new Car(p, slotIndex + 1);
	           list.add(slots[slotIndex]);
	       }
	       else
	       {
	           slots[slotIndex] = new Bike(p, slotIndex + 1);
	           list.add(slots[slotIndex]);
	       }
	       System.out.println("Vehicle Parked at Slot: " + (slotIndex + 1));
	   }
	   
	   // ---------------- UNPARK ----------------
	   
	   void unpark()
	   {
	       System.out.print("Enter your plate number: ");
	       String p = sc.next();
	       for (int i = 0; i < TOTAL_SLOTS; i++)
	       {
	           Vehicle v = slots[i];
	           if (v != null && v.plate.equals(p))
	           {
	               long outTime = v.getOutTime();
	               System.out.println("");
	               System.out.println("========================================");
	               System.out.println("             PARKING RECEIPT            "); // print receipt
	               System.out.println("========================================");;
	               System.out.println("Plate No          : " + v.plate);
	               System.out.println("Vehicle Type      : " + v.type);
	               System.out.println("Slot No           : " + v.slot);
	               System.out.println("----------------------------------------");
	               System.out.println("In Time           : " + v.getFormattedTime(v.inTime));
	               System.out.println("Out Time          : " + v.getFormattedTime(outTime));
	               System.out.println("Duration          : " + v.getHours() + " hrs");
	               System.out.println("----------------------------------------");
	               System.out.println("Amount Paid       : ₹ " + v.getBill());
	               System.out.println("========================================");
	               System.out.println("      🚗 Thank you! Visit Again! 🚗     ");
	               System.out.println("========================================");
	               slots[i] = null; // free slot
	               list.remove(v);
	               return;
	           }
	       }
	       System.out.println("Vehicle Not Found!!");
	   }
	   
	   // ---------------- VIEW ----------------
	   
	   void view()
	   {
	       for (int i = 0; i < TOTAL_SLOTS; i++)
	       {
	           if (slots[i] == null) 
	           {
	               System.out.println("[" + (i+1) + " ❌ ] " );
	           }
	           
	           else if (slots[i].type.equals("Car"))
	           {
	        	   System.out.println("[" + (i+1) + " 🚗 ] " + slots[i].plate);
	           }
	           
	           else
	           {
	        	   System.out.println("[" + (i+1) + " 🏍️ ] " + slots[i].plate);
	           }
	       }
	       System.out.println("\n\n❌ = Empty   🚗 = Car   🏍️ = Bike");
	   }
	   
	   // ---------------- SEARCH ----------------
	   
	   void search()
	   	{
	       System.out.print("Enter your plate number: ");
	       String p = sc.next();
	       for (int i = 0; i < TOTAL_SLOTS; i++)
	       	{
	           Vehicle v = slots[i];
	           if (v != null && v.plate.equals(p))
	           	{
	               double hrs = v.getHours();
	               System.out.println("Vehicle Found!!!");
	               System.out.println("Slot              : " + v.slot);
	               System.out.println("Type              : " + v.type);
	               System.out.println("In Time           : " + v.getFormattedTime(v.inTime));
	               System.out.println("Parked Duration   : " + hrs + " hrs");
	               return;
	           	}	
	       	}
	       System.out.println("Vehicle not found!!");
	   	}
	}

public class Main 
{
		   public static void main(String[] args)
		   	{
		       Scanner sc = new Scanner(System.in);
		       SystemApp app = new SystemApp();
		       int ch;
		       do {
		           System.out.println("\n------ Welcome to Parking Management System ------");
		           System.out.println("\n1. Register Admin");
		           System.out.println("2. Login");
		           System.out.println("3. Exit");
		           System.out.print("Enter choice: ");
		           ch = sc.nextInt();
		           switch (ch)
		           {
		               case 1:
		               	app.register(); // call register
		               	break;
		               	
		               case 2:
		               	app.login(); // call login
		               	break;
		               	
		               case 3:
		               	System.out.println("Exiting...");
		               	break;
		               	
		               default:
		               	System.out.println("Invalid Choice");
		           }
		       }
		       while (ch != 3);
		      
		       sc.close(); // close scanner
		   }
}