
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
    vus: 100,
    duration: '30s',
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';

export default function () {
    const response = http.get(
        `${BASE_URL}/api/notifications?page=0&size=20`,
        {
            headers: {
                Authorization: `Bearer ${__ENV.API_TOKEN}`,
                Accept: 'application/json',
            },
        }
    );

    check(response, {
        'status is 200': (r) => r.status === 200,
        'response contains data': (r) => r.body && r.body.length > 0,
    });

    sleep(1);
}
