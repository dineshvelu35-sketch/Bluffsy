package com.bluffsy.game.data

/**
 * The built-in word bank. One line per word: word | hint the impostor may see | close twin word used in
 * Undercover | level (1 easy, 2 medium, 3 tricky). Words are unique across all categories (unit-tested).
 */
object Words {
    private fun cat(id: String, name: String, lines: String) = Category(
        id, name,
        lines.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }.map { l ->
            val p = l.split("|").map { it.trim() }
            Word(p[0], p[1], p[2], p[3].toInt())
        },
    )

    val all: List<Category> = listOf(
        cat("food", "Indian food", """
            Biryani|rice|Pulao|1
            Dosa|breakfast|Uttapam|1
            Samosa|tea-time snack|Kachori|1
            Idli|steamed|Dhokla|1
            Pani Puri|street stall|Bhel Puri|1
            Gulab Jamun|sweet|Rasgulla|1
            Masala Chai|hot drink|Filter Coffee|1
            Chapati|round|Paratha|1
            Curd Rice|cool|Lemon Rice|1
            Jalebi|spiral|Imarti|1
            Butter Chicken|gravy|Paneer Tikka|2
            Vada Pav|Mumbai|Pav Bhaji|2
            Payasam|festival sweet|Kheer|2
            Ven Pongal|ghee|Upma|2
            Rasam|tangy|Sambar|2
            Chole Bhature|Punjabi|Puri Masala|2
            Mysore Pak|ghee sweet|Besan Ladoo|2
            Lassi|glass|Buttermilk|2
            Appam|Kerala|Idiyappam|3
            Modak|Ganesha|Kozhukattai|3
            Thepla|flatbread|Thalipeeth|3
            Avial|mixed vegetables|Kootu|3
            Litti Chokha|Bihar|Dal Baati|3
        """),
        cat("cricket", "Cricket", """
            Sixer|boundary|Four|1
            Umpire|decision|Referee|1
            Wicket|stumps|Bails|1
            Helmet|safety|Pads|1
            Captain|leader|Vice Captain|1
            Toss|coin|Innings|1
            Stadium|crowd|Ground|1
            Cricket Bat|willow|Tennis Racket|1
            Gully Cricket|street|Tennis Ball Cricket|1
            Yorker|bowling|Bouncer|2
            Free Hit|no ball|Wide Ball|2
            Duck|zero|Golden Duck|2
            Powerplay|fielding|Death Overs|2
            Hat-trick|three|Maiden Over|2
            Run Out|throw|Stumping|2
            Commentator|mic|Anchor|2
            Super Over|tie|Penalty Shootout|2
            Googly|spin|Doosra|3
            Nightwatchman|evening|Runner|3
            DRS|review|Third Umpire|3
            Silly Point|close|Short Leg|3
            Follow-on|Test match|Declaration|3
        """),
        cat("fest", "Festivals", """
            Diwali|lights|Karthigai Deepam|1
            Holi|colours|Rang Panchami|1
            Raksha Bandhan|sister|Bhai Dooj|1
            Pongal|sugarcane|Sankranti|1
            Christmas|December|New Year|1
            Eid|crescent moon|Ramzan|1
            Crackers|noise|Sparklers|1
            Sweets Box|gift|Dry Fruits Box|1
            New Clothes|shopping|Gift Hamper|1
            Oil Lamp|light|Candle|1
            Onam|flowers|Vishu|2
            Navratri|nine nights|Durga Puja|2
            Ganesh Chaturthi|idol|Janmashtami|2
            Dandiya|sticks|Garba|2
            Rangoli|doorstep|Kolam|2
            Ugadi|new year|Gudi Padwa|2
            Christmas Tree|star|Crib|2
            Golu|dolls|Nativity Scene|3
            Lohri|bonfire|Bihu|3
            Karva Chauth|moon|Teej|3
            Bhogi|old things|Bonfire|3
            Kumbh Mela|river|Pilgrimage|3
        """),
        cat("home", "Around the house", """
            Pressure Cooker|whistle|Mixer Grinder|1
            Ceiling Fan|blades|Table Fan|1
            TV Remote|buttons|Mobile Phone|1
            Pillow|sleep|Blanket|1
            Fridge|cold|Freezer|1
            Broom|sweep|Mop|1
            Cupboard|clothes|Bookshelf|1
            Sofa|sit|Diwan|1
            Mirror|reflection|Photo Frame|1
            Gas Stove|flame|Induction Stove|1
            Calendar|dates|Wall Clock|2
            Pooja Room|lamp|Prayer Hall|2
            Doorbell|guest|Intercom|2
            Inverter|power cut|Generator|2
            Tiffin Box|lunch|Water Bottle|2
            Iron Box|clothes|Hair Dryer|2
            Water Heater|bath|Bucket|2
            Mosquito Net|night|Mosquito Bat|2
            Shoe Rack|door|Umbrella Stand|2
            Washing Machine|spin|Dishwasher|2
            Tulsi Plant|courtyard|Money Plant|3
            Grinding Stone|batter|Mortar|3
            Steel Almirah|lock|Locker|3
            Swing Chair|relax|Rocking Chair|3
        """),
        cat("wed", "Wedding season", """
            Mehendi|hands|Haldi|1
            Groom|horse|Bride|1
            Wedding Card|invite|Return Gift|1
            Band Baaja|music|DJ|1
            Photographer|album|Videographer|1
            Silk Saree|wear|Lehenga|1
            Gift Envelope|cash|Gift Box|1
            Relatives|crowd|Neighbours|1
            Buffet|plates|Banana Leaf Meal|2
            Mangalsutra|necklace|Toe Ring|2
            Reception|stage|Engagement|2
            Sangeet|dance|Cocktail Night|2
            Turban|head|Sehra|2
            Mandapam|venue|Banquet Hall|2
            Honeymoon|after the wedding|Family Trip|2
            Matchmaker|alliance|Matrimony Site|2
            Baraat|procession|Varmala|3
            Kanyadaan|parents|Saat Phere|3
            Muhurtham|auspicious time|Horoscope|3
            Nadaswaram|music|Shehnai|3
            Joota Chupai|shoes|Kaleera|3
            Kasi Yatra|groom walks off|Vidaai|3
        """),
        cat("india", "Around India", """
            Taj Mahal|marble|Red Fort|1
            Goa|beach|Pondicherry|1
            Mumbai|local train|Kolkata|1
            Kashmir|snow|Manali|1
            Delhi|capital|Chandigarh|1
            Chennai|Marina beach|Hyderabad|1
            Himalayas|mountains|Western Ghats|1
            Ganga|river|Yamuna|1
            Kerala|backwaters|Coorg|2
            Ooty|toy train|Kodaikanal|2
            Jaipur|pink|Udaipur|2
            Varanasi|ghats|Rishikesh|2
            Madurai|temple|Rameswaram|2
            Gateway of India|arch|India Gate|2
            Golden Temple|Amritsar|Lotus Temple|2
            Darjeeling|tea|Munnar|2
            Kanyakumari|southern tip|Dhanushkodi|2
            Andaman|islands|Lakshadweep|2
            Ladakh|bike trip|Spiti|3
            Hampi|ruins|Mahabalipuram|3
            Rann of Kutch|white desert|Thar Desert|3
            Sundarbans|tigers|Gir Forest|3
        """),
        cat("animals", "Animals", """
            Elephant|trunk|Rhino|1
            Cat|meow|Dog|1
            Peacock|feathers|Parrot|1
            Monkey|banana|Squirrel|1
            Cow|milk|Buffalo|1
            Snake|slither|Lizard|1
            Tiger|stripes|Lion|1
            Rabbit|carrot|Guinea Pig|1
            Crow|black|Sparrow|1
            Fish|water|Prawn|1
            Owl|night|Bat|2
            Crocodile|river|Turtle|2
            Camel|desert|Horse|2
            Penguin|ice|Seal|2
            Donkey|load|Mule|2
            Bear|honey|Panda|2
            Giraffe|neck|Zebra|2
            Kangaroo|pouch|Koala|2
            Octopus|eight|Jellyfish|3
            Chameleon|colours|Gecko|3
            Mongoose|fight|Ferret|3
            Firefly|glow|Butterfly|3
            Woodpecker|tree|Kingfisher|3
        """),
        cat("office", "Office life", """
            Meeting|calendar|Conference Call|1
            Boss|cabin|Manager|1
            Salary|month end|Bonus|1
            Laptop|work|Desktop|1
            Coffee Break|pantry|Lunch Break|1
            Office Lift|floors|Staircase|1
            ID Card|neck|Visiting Card|1
            Printer|paper|Photocopier|1
            Leave Letter|holiday|Sick Leave|1
            Appraisal|rating|Promotion|2
            Deadline|rush|Weekend Work|2
            Notice Period|leaving|Resignation|2
            Work From Home|pyjamas|Hybrid Work|2
            Team Outing|trip|Office Party|2
            Mute Button|calls|Camera Off|2
            Excel Sheet|cells|PowerPoint|2
            Office Gossip|whisper|Rumour|2
            Interview|questions|Group Discussion|2
            Overtime|late|Night Shift|2
            Reply All|email|CC|3
            Standup|daily|Retro|3
            Biometric|thumb|Attendance Register|3
            Annual Day|stage|Award Function|3
        """),
        cat("jobs", "Jobs", """
            Doctor|hospital|Nurse|1
            Teacher|class|Principal|1
            Police|uniform|Security Guard|1
            Pilot|cockpit|Air Hostess|1
            Chef|kitchen|Waiter|1
            Auto Driver|meter|Cab Driver|1
            Farmer|field|Gardener|1
            Barber|haircut|Beautician|1
            Shopkeeper|counter|Salesman|1
            Tailor|stitch|Dhobi|2
            Postman|letters|Courier Boy|2
            Lawyer|court|Judge|2
            Astrologer|stars|Palmist|2
            Electrician|wires|Plumber|2
            Dentist|teeth|Eye Doctor|2
            Priest|temple|Choir Singer|2
            Mechanic|garage|Car Washer|2
            Journalist|news|News Reader|2
            Potter|clay|Sculptor|3
            Archaeologist|dig|Historian|3
            Carpenter|wood|Welder|3
            Fisherman|net|Boatman|3
        """),
        cat("kids", "Kids corner", """
            Balloon|air|Bubble|1
            Ice Cream|cone|Kulfi|1
            School Bag|books|Lunch Box|1
            Swing|park|Slide|1
            Teddy Bear|soft|Doll|1
            Cartoon|TV|Comic Book|1
            Chocolate|sweet|Candy|1
            Crayons|colour|Sketch Pens|1
            Birthday Cake|candles|Cupcake|1
            Puzzle|pieces|Building Blocks|1
            Toy Car|wheels|Toy Train|1
            Water Gun|splash|Water Balloon|1
            Story Book|bedtime|Colouring Book|1
            Hide and Seek|count|Catch|2
            Kite|string|Paper Plane|2
            Homework|teacher|Exam|2
            Merry-go-round|fair|Giant Wheel|2
            Pencil Box|school|Geometry Box|2
            Magic Show|tricks|Puppet Show|2
            Sandcastle|beach|Mud House|2
        """),
        cat("tech", "Phones and gadgets", """
            WhatsApp|messages|Telegram|1
            Selfie|camera|Group Photo|1
            Charger|battery|Power Bank|1
            Password|secret|OTP|1
            Wi-Fi|internet|Hotspot|1
            Earphones|music|Speaker|1
            Smart TV|channels|Projector|1
            Ringtone|call|Alarm|1
            Emoji|faces|Sticker|1
            YouTube|videos|Instagram|1
            UPI|payment|Net Banking|2
            Smartwatch|wrist|Fitness Band|2
            Screenshot|capture|Screen Recording|2
            Family Group|chat|Broadcast List|2
            Voice Note|record|Phone Call|2
            Google Maps|directions|GPS|2
            Bluetooth|pair|NFC|2
            Dark Mode|night|Night Light|2
            Spam Call|unknown number|Missed Call|2
            Captcha|robot|Login|3
            Cloud Backup|storage|Pen Drive|3
            Software Update|new version|Factory Reset|3
        """),
        cat("travel", "Travel", """
            Train|platform|Metro|1
            Suitcase|packing|Backpack|1
            Hotel|room|Homestay|1
            Flight|wings|Helicopter|1
            Auto Rickshaw|three wheels|Cycle Rickshaw|1
            Map|directions|Compass|1
            Airport|planes|Railway Station|1
            Passport|stamp|Visa|2
            Tent|camping|Caravan|2
            Window Seat|view|Aisle Seat|2
            Toll Gate|highway|Petrol Bunk|2
            Lighthouse|coast|Watchtower|2
            Road Trip|car|Bike Ride|2
            Beach Resort|sea|Hill Resort|2
            Ticket Checker|train|Bus Conductor|2
            Boarding Pass|gate|Train Ticket|2
            Hill Station|cold|Valley|2
            Tatkal|booking|Waiting List|3
            Ferry|boat|Houseboat|3
            Sleeper Bus|overnight|Night Train|3
            Travel Sickness|nausea|Jet Lag|3
        """),
        cat("cinema", "Cinema night", """
            Interval|break|Climax|1
            Popcorn|snack|Nachos|1
            Hero|fans|Villain|1
            Ticket|counter|Seat Number|1
            Song|dance|Background Music|1
            Heroine|female lead|Comedian|1
            Director|action|Producer|1
            Movie Poster|wall|Banner|1
            Trailer|preview|Teaser|2
            Stunt|action scene|Fight Scene|2
            Remake|again|Sequel|2
            First Day First Show|crowd|Premiere|2
            Subtitles|text|Dubbing|2
            3D Glasses|screen|VR Headset|2
            Theatre Canteen|samosa|Food Court|2
            Mass Entry|whistles|Slow Motion|2
            Award Show|trophy|Film Festival|2
            Cameo|surprise|Guest Role|3
            Box Office|money|Ratings|3
            Dubbed Movie|language|Silent Movie|3
            Censor Certificate|U/A|Rating Board|3
        """),
        cat("sport", "Games and sports", """
            Football|goal|Hockey|1
            Chess|king|Checkers|1
            Badminton|shuttle|Tennis|1
            Swimming|pool|Diving|1
            Yoga|mat|Meditation|1
            Volleyball|net|Throwball|1
            Running Race|track|Relay Race|1
            Gym|weights|Aerobics|1
            Snakes and Ladders|dice|Ludo|1
            Kabaddi|raid|Kho Kho|2
            Marathon|run|Cycling|2
            Carrom|striker|Ludo|2
            Wrestling|mud|Boxing|2
            Table Tennis|paddle|Squash|2
            Treasure Hunt|clues|Musical Chairs|2
            Gilli Danda|stick|Lagori|3
            Archery|arrow|Shooting|3
            Skating|wheels|Skiing|3
            Golf|hole|Polo|3
            Pallanguzhi|shells|Pachisi|3
        """),
        cat("kitchen", "In the kitchen", """
            Tawa|roti|Kadai|1
            Spoon|stir|Ladle|1
            Knife|cut|Peeler|1
            Rolling Pin|roti|Chopping Board|1
            Salt|taste|Sugar|1
            Turmeric|yellow|Chilli Powder|1
            Coconut|grate|Groundnut|2
            Pickle Jar|mango|Ghee Jar|2
            Spice Box|seven spices|Sugar Tin|2
            Strainer|tea|Sieve|2
            Microwave|heat|Oven|2
            Gas Cylinder|delivery|Water Can|2
            Curry Leaves|tadka|Coriander|2
            Tiffin Carrier|stack|Thermos Flask|2
            Banana Leaf|serve|Paper Plate|3
            Asafoetida|smell|Fenugreek|3
            Copper Pot|water|Clay Pot|3
        """),
        cat("school", "School days", """
            Blackboard|chalk|Whiteboard|1
            Uniform|daily|Sports Dress|1
            School Bus|morning|School Van|1
            Recess|bell|Lunch Hour|1
            Report Card|marks|Answer Sheet|1
            Headmaster|office|Class Teacher|1
            Assembly|line up|PT Period|2
            Tuition|evening|Coaching Class|2
            Board Exam|tenth|Unit Test|2
            Bench Mate|sits next|Best Friend|2
            Science Project|model|Craft Work|2
            Punishment|stand up|Imposition|2
            Excursion|bus trip|Picnic|2
            Ink Pen|blue|Ball Pen|3
            Hall Ticket|exam entry|Admit Card|3
            Roll Number|attendance|Register Number|3
        """),
        cat("nature", "Weather and nature", """
            Rain|umbrella|Drizzle|1
            Sun|hot|Moon|1
            Rainbow|colours in the sky|Sunset|1
            Tree|shade|Bush|1
            River|flow|Lake|1
            Mountain|climb|Hill|1
            Thunder|loud|Lightning|2
            Monsoon|June|Winter|2
            Waterfall|falling water|Fountain|2
            Cyclone|wind|Storm|2
            Fog|white|Smoke|2
            Coconut Tree|tall|Palm Tree|2
            Earthquake|shake|Landslide|3
            Mangrove|swamp|Marsh|3
            Hailstones|ice|Snowfall|3
            Dew|morning grass|Frost|3
        """),
    )

    fun byId(id: String): Category? = all.firstOrNull { it.id == id }
}
