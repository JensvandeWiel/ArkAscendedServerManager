# Setting up your first server

In this section we will set up your first server using the manager. We will go through the process of creating a new server, configuring it, and starting it.

## Step 0: Open the manager
Open the manager by looking it up in the start menu, when it's open, it should look like this:
![manager_info_page.png](manager_info_page.png)

## Step 1: Open the servers overview
Click on the servers overview in the left sidebar.
![servers_overview.png](servers_overview.png)

## Step 2: Click on the create server button
Click on the create server button in the top right corner, this will create a new server and open the server configuration page.
![create_server_button.png](create_server_button.png)
## Step 3: Install the server
Now click the install button, the installer will start and install the server. This process may take a while, and you can follow the progress on the info page.
> Do not close the manager while the installer is running.
{style="warning"}

During the installation process it will look like this:
![installing_server](installing_server.png)
## Step 4: Configure the server
After the installation is complete, you can configure the server using the tabs on the server page (including **Environment**, **Rules**, **Player**, **Dino Settings**, **Tables**, **Structures & Items**, **Admin & Security**, **Advanced & Launch**, **Chat & HUD**, and the raw **Config Editor**).

- Press **Ctrl+F** anywhere on a server page to open the global option search palette, then click a result to jump directly to and highlight that setting.
- Hover over a property name to see a description of what it does.
- Click **Save** when done — this writes `GameUserSettings.ini` and `Game.ini` (preserving unknown/custom keys) and regenerates `startup.bat`.

See [](Server-Configuration.md) for a full breakdown of all tabs.

## Step 5: Start the server
After you have configured the server, you can start it by clicking on the start button. This will start the server and you can follow its status on the **Info** page.
> If you enabled **ASA API** during configuration, run an install/update first so both the API and `Overseer.exe` are installed. With ASA API enabled, live server logs appear directly on the **Info** tab.
{style="note"}
