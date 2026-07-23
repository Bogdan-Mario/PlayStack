import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 200 },
    { duration: '3m', target: 200 },
    { duration: '30s', target: 0 },
  ],
};

export default function () {
  http.post('http://127.0.0.1:5000/vector', JSON.stringify([1,2,3,4,5,6,7,8]), {headers: {'Content-Type': 'application/json'}});
  sleep(0.5);
}
