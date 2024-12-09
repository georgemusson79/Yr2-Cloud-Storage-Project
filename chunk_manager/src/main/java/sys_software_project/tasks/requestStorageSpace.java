package sys_software_project.tasks;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

import sys_software_project.PacketType;
import sys_software_project.SharedData;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.Status;

public class requestStorageSpace extends Task {
    private FileMgrContainerConn fileContainer;
    private long kb;
    public SharedData response = new SharedData(false);
    private boolean alreadyRecievedResponse = false;

    public requestStorageSpace(long kb, FileMgrContainerConn fileContainer) {
        this.fileContainer = fileContainer;
        this.kb = kb;

    }

 
    


    @Override
    
    public void doTask() {
        fileContainer.sendData(new Packet(new DataWithID(this.kb, this.taskID), PacketType.ALLOCATE_SPACE));

            try {
            // //pause until response from file container is recieved if response hasnt already been recieved
            if (!this.alreadyRecievedResponse) response.waitForUpdate();            


            System.out.println("got response: "+this.response.get());
            this.status = Status.COMPLETE;
            
        } catch (InterruptedException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        
    }





    @Override
    public void sendResponse(Object data) {



    System.out.printf("here\n");
    this.response.set(data);
    this.alreadyRecievedResponse = true;


    }
}
