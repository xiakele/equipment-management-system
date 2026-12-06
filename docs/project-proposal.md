# OOP Final Project Proposal

## Lanke Xia lx2309, Yuehang Sha ys6588, Xiaoyu Zhang xz4982

# **Background**

A campus equipment warehouse lends shared items, such as cameras, laptops, and batteries, to students, TAs, and professors. These items pass through many hands. When loans are tracked on paper or in a spreadsheet, it is hard to see what is available, who has an item, and when it should come back. Equipment is also often lent in sets, so a missing accessory is easy to overlook.

We propose a desktop application that manages the lending process from request to return. Users will have a simple way to find and borrow equipment, and administrators will have one place to track items and manage loans.

# **Users of the system**

• **Users (students, TAs, and professors)** will search for items, check item status, request items for check-out, return items, and extend loans.

• **Administrators (student workers and faculty administrators)** will review requests, process check-outs and check-ins, and update item status. Administrators with a higher level of control will also manage items and accounts.

# **Main features**

• **Lending:** users request available items. Accepted items may be kept for a fixed period, after which they must be checked in or extended.

• **Tracking:** the system will show the status and current holder of each item and keep a record of its loans.

• **Permissions:** different types of users will have different borrowing permissions, and different types of administrators will have different levels of control.

• **Bundles:** a device can be checked out together with its accessories, for example a camera with batteries.

Specific loan periods, borrowing limits, and permission settings will be decided during the design phase.

# **General framework**

User and administrator types will be modeled through inheritance, with polymorphism used where their permissions differ. Device and Accessory will be types of Item, and a Device will aggregate its Accessories. Requests and loan records will connect users to items. The interface, application logic, and data storage will be kept separate.

# **Implementation and deliverables**

The system will be written in Java with a graphical user interface and local data storage. We will deliver use case diagrams with descriptions, sequence diagrams, class diagrams, a working application, and a GitHub repository showing each member’s contributions.